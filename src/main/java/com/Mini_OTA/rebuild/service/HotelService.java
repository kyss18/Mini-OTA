package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.component.HotelStorage;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqCreateHotelDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqUpdateHotelDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelPaginate;
import com.Mini_OTA.rebuild.domain.response.Amenity.ResAmenityDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTO;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import com.Mini_OTA.rebuild.search.event.HotelDeletedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.Mini_OTA.rebuild.error.exception.BadRequestException;
import com.Mini_OTA.rebuild.error.exception.ForbiddenException;
import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.HotelCrud;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
public class HotelService extends BaseCrudService<Hotel, Long, ReqCreateHotelDTO, ReqUpdateHotelDTO, Hotel, ResHotelDTo>
        implements HotelCrud {
    private static final double NEARBY_MAX_RADIUS_KM = 100;

    private final HotelRepository hotelRepository;
    private final WardRepository wardRepository;
    private final UserRepository userRepository;
    private final AuthorizeUtil authorizeUtil;

    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomService roomService;
    private final MediaService mediaService;
    private final ApplicationEventPublisher eventPublisher;

    public HotelService(HotelRepository hotelRepository, ProvinceRepository provinceRepository,
                        HotelStorage hotelStorage, WardRepository wardRepository, UserRepository userRepository, AuthorizeUtil authorizeUtil,
                        RoomRepository roomRepository, RoomTypeRepository roomTypeRepository, RoomService roomService, MediaService mediaService,
                        ApplicationEventPublisher eventPublisher) {
        super(hotelRepository);
        this.eventPublisher = eventPublisher;
        this.hotelRepository = hotelRepository;
        this.wardRepository = wardRepository;
        this.userRepository = userRepository;
        this.authorizeUtil = authorizeUtil;

        this.roomRepository = roomRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.roomService = roomService;
        this.mediaService = mediaService;

    }

    // ===================== BaseCrudService hooks =====================
    // POST   /hotels      -> create   (inherited; HOTEL_CREATE = admin only)
    // PUT    /hotels      -> update(req.getId(), req) (OVERRIDDEN: hotel + ward errors in one 404)
    // GET    /hotels/{id} -> findById (OVERRIDDEN: not found is 400, not 404)
    // DELETE /hotels/{id} -> delete   (inherited)
    // Every write publishes an ES sync event; the listener runs only after commit.

    // Used by delete: not found -> 404 "Hotel not exist".
    @Override
    protected Hotel getEntity(Long id) {
        return this.hotelRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Hotel not exist"));
    }

    @Override
    protected void validateCreate(ReqCreateHotelDTO req) {
        if (this.wardRepository.findById(req.getWardId()).isEmpty()) {
            throw new BadRequestException("Ward not found");
        }
    }

    // Nobody is linked to the new hotel here (not even the caller): users join it through
    // POST /users or PUT /admin/users/{id} with hotelId.
    @Override
    protected Hotel toEntity(ReqCreateHotelDTO req) {
        Ward ward = this.wardRepository.findById(req.getWardId())
                .orElseThrow(() -> new BadRequestException("Ward not found"));
        Province province = ward.getProvince();
        Hotel hotel = new Hotel();
        hotel.setName(req.getName());
        hotel.setAddress(req.getAddress() + ", " + ward.getName() + ", " + province.getName());
        hotel.setLatitude(req.getLatitude());
        hotel.setLongitude(req.getLongitude());
        hotel.setImage(req.getImage());
        hotel.setWard(ward);
        return hotel;
    }

    // Index in Elasticsearch after commit (dropped on rollback).
    @Override
    protected void afterCreate(Hotel hotel) {
        this.eventPublisher.publishEvent(HotelsDocuments.from(hotel));
    }

    // OVERRIDES the template: a missing hotel and a missing ward are reported together in one
    // 404 (the inherited getEntity would report the hotel alone first).
    @Override
    @Transactional
    public Hotel update(Long id, ReqUpdateHotelDTO req) {
        Optional<Hotel> hotel = this.hotelRepository.findById(id);
        Optional<Ward> ward = this.wardRepository.findById(req.getWardId());
        List<String> error = new ArrayList<>();
        if (hotel.isEmpty()) {
            error.add("Hotel not exist");
        }
        if (ward.isEmpty()) {
            error.add("Ward not exist");
        }
        if (!error.isEmpty()) {
            throw new ResourceNotFoundException(error);
        }
        Hotel entity = hotel.get();
        validateUpdate(entity, req);
        updateEntity(entity, req);
        Hotel saved = this.hotelRepository.save(entity);
        afterUpdate(saved);
        return toWriteResponse(saved);
    }

    @Override
    protected void validateUpdate(Hotel hotel, ReqUpdateHotelDTO req) {
        requireOwnHotel(hotel, "HOTEL_UPDATE_ALL");
    }

    // image null = keep the current image. The ward was checked by update().
    @Override
    protected void updateEntity(Hotel hotel, ReqUpdateHotelDTO req) {
        if (req.getImage() != null) {
            hotel.setImage(req.getImage());
        }
        hotel.setName(req.getName());
        hotel.setAddress(req.getAddress());
        hotel.setLatitude(req.getLatitude());
        hotel.setLongitude(req.getLongitude());
        hotel.setWard(this.wardRepository.findById(req.getWardId())
                .orElseThrow(() -> new ResourceNotFoundException("Ward not exist")));
    }

    // Re-index in Elasticsearch after commit (same _id -> overwrite).
    @Override
    protected void afterUpdate(Hotel hotel) {
        this.eventPublisher.publishEvent(HotelsDocuments.from(hotel));
    }

    // Room.bookingRooms không còn cascade REMOVE (không xoá lịch sử booking)
    // -> hotel còn booking thì chặn 409 thay vì để lỗi khoá ngoại 500.
    @Override
    protected void validateDelete(Hotel hotel) {
        requireOwnHotel(hotel, "HOTEL_DELETE_ALL");
        if (this.roomRepository.countBookingsByHotelId(hotel.getId()) > 0) {
            throw new Confict("Hotel has bookings and cannot be deleted");
        }
    }

    // Xoá khách sạn kéo theo TOÀN BỘ ảnh của nó và của mọi phòng (thumbnail + panorama;
    // file R2 xoá sau khi commit) cùng tour 360° (khoá ngoại ON DELETE CASCADE), tất cả
    // trong một transaction — lỗi thì rollback hết. Không cần cảnh báo hotspot như xoá
    // phòng: hotspot chỉ nối trong cùng khách sạn nên không còn gì tham chiếu ở ngoài.
    @Override
    protected void beforeDelete(Hotel hotel) {
        Long id = hotel.getId();
        for (Room room : this.roomRepository.findByHotel_Id(id)) {
            this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM, room.getId());
        }
        for (RoomType roomType : this.roomTypeRepository.findByHotelIdOrderByIdAsc(id)) {
            this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, roomType.getId());
        }
        this.mediaService.deleteAllOfOwner(MediaOwnerType.HOTEL, id);
        // Phòng phải xoá TRƯỚC loại phòng (xem RoomService.deleteRoomsOfHotel).
        this.roomService.deleteRoomsOfHotel(id);
    }

    // Remove from Elasticsearch after commit (dropped on rollback).
    @Override
    protected void afterDelete(Hotel hotel) {
        this.eventPublisher.publishEvent(new HotelDeletedEvent(String.valueOf(hotel.getId())));
    }

    // Without the *_ALL permission the caller must belong to this hotel (User.hotel) -> else 403.
    private void requireOwnHotel(Hotel hotel, String allAuthority) {
        if (!this.authorizeUtil.check_role_all(allAuthority)) {
            User caller = this.userRepository.getReferenceById(JwtUtils.getIdUserLogin());
            if (caller.getHotel() == null || !caller.getHotel().getId().equals(hotel.getId())) {
                throw new ForbiddenException("You are not authorized to update this hotel");
            }
        }
    }

    // OVERRIDES the template: a missing hotel is 400 "Hotel not found" here (404 on delete).
    @Override
    @Transactional(readOnly = true)
    public ResHotelDTo findById(Long id) {
        Hotel hotel = this.hotelRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Hotel not found"));
        validateRead(hotel);
        return toReadResponse(hotel);
    }

    @Override
    protected Hotel toWriteResponse(Hotel hotel) {
        return hotel;
    }

    // Detail: public rooms, amenities sorted by id, averagePrice.
    @Override
    protected ResHotelDTo toReadResponse(Hotel hotel) {
        ResHotelDTo resHotelDTo = new ResHotelDTo();
        resHotelDTo.setId(hotel.getId());
        resHotelDTo.setName(hotel.getName());
        resHotelDTo.setAddress(hotel.getAddress());
        resHotelDTo.setLatitude(hotel.getLatitude());
        resHotelDTo.setLongitude(hotel.getLongitude());
        resHotelDTo.setWard(hotel.getWard());
        resHotelDTo.setImage(hotel.getImage());
        resHotelDTo.setRooms(this.roomService.toPublicRoomDTOs(hotel.getRooms()));
        resHotelDTo.setAveragePrice(hotel.getAveragePrice());
        resHotelDTo.setAmenities(hotel.getAmenities().stream()
                .sorted(Comparator.comparing(Amenities::getId))
                .map(ResAmenityDTO::from)
                .toList());
        return resHotelDTo;
    }

    // Must hide the system hotel (id 0) and scope owners/staff — use getAll().
    @Override
    public Page<ResHotelDTo> findAll(Pageable pageable) {
        throw new UnsupportedOperationException("HotelService.findAll(Pageable) is not supported; use getAll()");
    }

    // Khách sạn trong bán kính quanh (lat, lng), gần nhất trước — không phân trang vì bán
    // kính đã giới hạn số kết quả (tối đa NEARBY_MAX_RADIUS_KM).
    @Override
    @Transactional(readOnly = true)
    public List<ResHotelDTo> getNearby(double lat, double lng, double radiusKm, String query) throws ExceptMessage {
        if (!(lat >= -90 && lat <= 90) || !(lng >= -180 && lng <= 180)) {
            throw new ExceptMessage("Invalid coordinates");
        }
        if (!(radiusKm > 0 && radiusKm <= NEARBY_MAX_RADIUS_KM)) {
            throw new ExceptMessage("radiusKm must be between 0 and " + NEARBY_MAX_RADIUS_KM);
        }
        String name = query == null || query.isBlank() ? null : query.trim();
        List<Hotel> nearby = this.hotelRepository.findNearby(lat, lng, radiusKm * 1000, name);
        Map<Long, List<ResRoomDTO>> roomsByHotel = roomsByHotel(nearby);
        return nearby.stream()
                .map(t -> toListDTO(t, roomsByHotel))
                .toList();
    }

    // Phòng (ResRoomDTO) của cả danh sách hotel — map theo lô (roomType + views
    // đổ sẵn bằng 2 query) thay vì từng hotel một, kèm tag khuyến mãi của
    // từng phòng (DISCOUNT_API.md mục 4) — 1 query cho cả lô.
    private Map<Long, List<ResRoomDTO>> roomsByHotel(List<Hotel> hotels) {
        List<Room> rooms = new ArrayList<>();
        for (Hotel hotel : hotels) {
            if (hotel.getRooms() != null) {
                rooms.addAll(hotel.getRooms());
            }
        }
        List<ResRoomDTO> dtos = this.roomService.toPublicRoomDTOs(rooms);
        Map<Long, List<ResRoomDTO>> result = new HashMap<>();
        for (int i = 0; i < rooms.size(); i++) {
            result.computeIfAbsent(rooms.get(i).getHotel().getId(), k -> new ArrayList<>()).add(dtos.get(i));
        }
        return result;
    }

    private static ResHotelDTo toListDTO(Hotel t, Map<Long, List<ResRoomDTO>> roomsByHotel) {
        ResHotelDTo dto = new ResHotelDTo();
        dto.setId(t.getId());
        dto.setName(t.getName());
        dto.setAddress(t.getAddress());
        dto.setImage(t.getImage());
        dto.setLatitude(t.getLatitude());
        dto.setLongitude(t.getLongitude());
        dto.setWard(t.getWard());
        dto.setRooms(roomsByHotel.getOrDefault(t.getId(), new ArrayList<>()));
        dto.setAveragePrice(t.getAveragePrice());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public ResHotelPaginate getAll(Specification<Hotel> spec, Pageable pageable){
        int current = (pageable.getPageNumber()) + 1;
        int pageSize = pageable.getPageSize();
        // Bug thật vừa vấp: hotel "Hệ thống" (id=0, sentinel chỉ để
        // User.hotel của admin toàn hệ thống trỏ vào — xem seedSystemHotel())
        // không hề bị lọc ở đây, nên nó lọt vào MỌI danh sách hotel công khai
        // (kể cả FE admin dùng danh sách này cho dropdown "Khách sạn phụ
        // trách" khi tạo/sửa user) như một hotel thật, dù ward=null, address
        // "N/A" — hiển thị ra là 1 dòng rác/gây nhầm "hotel Hệ thống" trông y
        // hệt 1 lựa chọn hotel thật. Luôn loại id=0 khỏi listing công khai —
        // nó không phải hotel để quản lý/gán, chỉ tồn tại vì FK users.hotel_id
        // bắt buộc phải trỏ vào 1 hàng có thật.
        Specification<Hotel> excludeSystemHotel = (root, query, cb) -> cb.notEqual(root.get("id"), 0L);
        Specification<Hotel> finalSpec = Specification.where(spec).and(excludeSystemHotel);

        // Bug thật vừa vấp: endpoint này công khai (khách chưa đăng nhập vẫn
        // gọi được, xem SecurityConfig) nên KHÔNG có @PreAuthorize để chặn
        // theo permission — nhưng đây cũng chính là API trang "Khách sạn" của
        // admin panel dùng để liệt kê. Owner/staff (hotelId != 0, != null)
        // trước đây thấy TOÀN BỘ hotel trong danh sách quản lý, dù
        // update_hotel/delete_hotel bên dưới đã chặn đúng (chỉ sửa/xoá được
        // hotel của mình) — thấy được nhưng không thao tác được vẫn là rò rỉ
        // dữ liệu (tên/địa chỉ hotel khác) + trải nghiệm sai (owner tưởng
        // mình quản lý được hotel không phải của mình). Chỉ lọc khi caller
        // THẬT SỰ là owner/staff (có hotel, khác hotel "Hệ thống" id=0) —
        // admin (hotelId=0) và khách/ẩn danh (hotelId=null hoặc chưa đăng
        // nhập) vẫn thấy đầy đủ, đúng hành vi tìm kiếm công khai.
        Optional<String> callerEmail = JwtUtils.getCurrentUserLogin();
        if (callerEmail.isPresent()) {
            Optional<User> caller = this.userRepository.findByEmail(callerEmail.get());
            if (caller.isPresent() && caller.get().getHotel() != null && !caller.get().getHotel().getId().equals(0L)) {
                Long ownHotelId = caller.get().getHotel().getId();
                Specification<Hotel> ownHotelOnly = (root, query, cb) -> cb.equal(root.get("id"), ownHotelId);
                finalSpec = Specification.where(finalSpec).and(ownHotelOnly);
            }
        }
        Page<Hotel> page = this.hotelRepository.findAll(finalSpec, pageable);
        Map<Long, List<ResRoomDTO>> roomsByHotel = roomsByHotel(page.getContent());
        ResHotelPaginate resUserPagniate=new ResHotelPaginate();
        Meta metaGet=new Meta();
        metaGet.setCurrent(current);
        metaGet.setPageSize(pageSize);
        metaGet.setTotal(page.getTotalElements());
        metaGet.setTotalPages(page.getTotalPages());
        List<ResHotelDTo> resUserList = new ArrayList<>();
        page.getContent().stream().forEach(t -> {
            ResHotelDTo resUser=toListDTO(t, roomsByHotel);

            resUserList.add(resUser);
        });
        resUserPagniate.setMeta(metaGet);
        resUserPagniate.setResult(resUserList);

        return resUserPagniate;

    }
}
