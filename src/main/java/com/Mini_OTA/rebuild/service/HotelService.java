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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
public class HotelService {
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

    // Transactional so the ES sync event below fires only after commit.
    @Transactional(rollbackFor = Exception.class)
    public Hotel create(ReqCreateHotelDTO hotelDto) throws ExceptMessage,Confict, IOException {
        Long user_id= JwtUtils.getIdUserLogin();
        User user =this.userRepository.getReferenceById(user_id);
        // Trước đây check "user đã có hotel chưa" bằng hotelRepository.
        // existsByUserId (Hotel.user, đã bỏ) — giờ 1 user chỉ thuộc đúng 1
        // hotel qua User.hotel (khoá ngoại 1-nhiều thật), nên tự nhiên đã
        // KHÔNG THỂ trỏ 2 hotel cùng lúc — kiểm tra field này đã có giá trị
        // chưa là đủ, không cần query riêng nữa.
        if (user.getHotel() != null){
            throw new Confict("Hotel already exists");
        }
        Optional<Ward> ward=this.wardRepository.findById(hotelDto.getWardId());
        if (ward.isEmpty()){
            throw new ExceptMessage("Ward not found");
        }
        Province province=ward.get().getProvince();
            Hotel hotel=new Hotel();
            hotel.setName(hotelDto.getName());
            hotel.setAddress(hotelDto.getAddress()+", "+ward.get().getName()+", "+province.getName());
        hotel.setLatitude(hotelDto.getLatitude());
        hotel.setLongitude(hotelDto.getLongitude());
        hotel.setImage(hotelDto.getImage());
            hotel.setWard(ward.get());
        //System.out.println("new hotel id = " + hotel.getId());
        Hotel created= hotelRepository.save(hotel);

        // Người tạo hotel tự động thành nhân viên/chủ đầu tiên của hotel đó
        // (giữ đúng hành vi cũ: tạo hotel xong thì user đó gắn liền với
        // hotel này), chỉ khác chiều gán — qua User.hotel thay vì Hotel.user.
        user.setHotel(created);
        this.userRepository.save(user);

        //this.fileService.upload_HotelImg(multipartFile,created.getId());

        // Index in Elasticsearch after commit (dropped on rollback). Before this,
        // hotels created here never reached search until edited or reindexed.
        this.eventPublisher.publishEvent(HotelsDocuments.from(created));
        return created;
    }
//    public void update(Long id,MultipartFile multipartFile) throws ExceptMessage, IOException {
//        Optional<Hotel> hotel=this.hotelRepository.findById(id);
//        if (hotel.isEmpty()){
//            throw new ExceptMessage("Hotel not found");
//        }
////        this.fileService.delete_HotelImg(id);
////        this.fileService.upload_HotelImg(multipartFile,hotel.get().getId());
//    }
//    public ResponseEntity<Resource> getImg(Long id) throws ExceptMessage {
//        Optional<Hotel> hotel=this.hotelRepository.findById(id);
//        if (hotel.isEmpty()){
//            throw new ExceptMessage("Hotel not found");
//        }
//        return this.fileService.get_HotelImg(id);
//    }
    @Transactional(readOnly = true)
    public ResHotelDTo getById(Long id) throws ExceptMessage{
        Optional<Hotel> hotel=this.hotelRepository.findById(id);
        if (hotel.isEmpty()){
            throw new ExceptMessage("Hotel not found");
        }
        ResHotelDTo resHotelDTo=new ResHotelDTo();
        resHotelDTo.setId(hotel.get().getId());
        resHotelDTo.setName(hotel.get().getName());
        resHotelDTo.setAddress(hotel.get().getAddress());
        resHotelDTo.setLatitude(hotel.get().getLatitude());
        resHotelDTo.setLongitude(hotel.get().getLongitude());
        resHotelDTo.setWard(hotel.get().getWard());
        resHotelDTo.setImage(hotel.get().getImage());
        resHotelDTo.setRooms(this.roomService.toPublicRoomDTOs(hotel.get().getRooms()));
        resHotelDTo.setAveragePrice(hotel.get().getAveragePrice());
        resHotelDTo.setAmenities(hotel.get().getAmenities().stream()
                .sorted(Comparator.comparing(Amenities::getId))
                .map(ResAmenityDTO::from)
                .toList());
        return resHotelDTo;
    }
    // Khách sạn trong bán kính quanh (lat, lng), gần nhất trước — không phân trang vì bán
    // kính đã giới hạn số kết quả (tối đa NEARBY_MAX_RADIUS_KM).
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
    // Xoá khách sạn kéo theo TOÀN BỘ ảnh của nó và của mọi phòng (thumbnail + panorama;
    // file R2 xoá sau khi commit) cùng tour 360° (khoá ngoại ON DELETE CASCADE), tất cả
    // trong một transaction — lỗi thì rollback hết. Không cần cảnh báo hotspot như xoá
    // phòng: hotspot chỉ nối trong cùng khách sạn nên không còn gì tham chiếu ở ngoài.
    @Transactional(rollbackFor = Exception.class)
    public void delete_hotel(Long id) throws IOException,NotFound,Forbidden{
        //this.fileService.delete_HotelImg(id);
        Long user_id= JwtUtils.getIdUserLogin();
        Optional<Hotel> hotel=this.hotelRepository.findById(id);
        if (hotel.isEmpty()){
            throw new NotFound("Hotel not exist");
        }
        if (!this.authorizeUtil.check_role_all("HOTEL_DELETE_ALL")){
            // "user này có thuộc hotel đang xoá không" giờ tra qua
            // User.hotel (đúng chiều 1-nhiều thật), không còn Hotel.user.
            User caller = this.userRepository.getReferenceById(user_id);
            if (caller.getHotel() == null || !caller.getHotel().getId().equals(hotel.get().getId())){
                throw new Forbidden("You are not authorized to update this hotel");
            }
        }
        // Room.bookingRooms không còn cascade REMOVE (không xoá lịch sử booking)
        // -> hotel còn booking thì chặn 409 thay vì để lỗi khoá ngoại 500.
        if (this.roomRepository.countBookingsByHotelId(id) > 0) {
            throw new Confict("Hotel has bookings and cannot be deleted");
        }
        for (Room room : this.roomRepository.findByHotel_Id(id)) {
            this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM, room.getId());
        }
        for (RoomType roomType : this.roomTypeRepository.findByHotelIdOrderByIdAsc(id)) {
            this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, roomType.getId());
        }
        this.mediaService.deleteAllOfOwner(MediaOwnerType.HOTEL, id);
        // Phòng phải xoá TRƯỚC loại phòng (xem RoomService.deleteRoomsOfHotel).
        this.roomService.deleteRoomsOfHotel(id);
        this.hotelRepository.deleteById(hotel.get().getId());
        //this.fileService.delete_hotel(id);
        // Remove from Elasticsearch after commit (dropped on rollback).
        this.eventPublisher.publishEvent(new HotelDeletedEvent(String.valueOf(id)));
    }

    // Transactional so the ES sync event below fires only after commit.
    @Transactional(rollbackFor = Exception.class)
    public Hotel update_hotel(ReqUpdateHotelDTO hotelDto) throws NotFound,Forbidden, IOException {
        Long user_id= JwtUtils.getIdUserLogin();
        Optional<Hotel> hotel=this.hotelRepository.findById(hotelDto.getId());
        Optional<Ward> ward=this.wardRepository.findById(hotelDto.getWardId());
        List<String> error=new ArrayList<>();
        if (hotel.isEmpty()){
            error.add("Hotel not exist");
        }
        if (ward.isEmpty()){
            error.add("Ward not exist");
        }
        if (!error.isEmpty()){
            throw new NotFound(error);
        }
        if (!this.authorizeUtil.check_role_all("HOTEL_UPDATE_ALL")){
            User caller = this.userRepository.getReferenceById(user_id);
            if (caller.getHotel() == null || !caller.getHotel().getId().equals(hotel.get().getId())){
                throw new Forbidden("You are not authorized to update this hotel");
            }
        }

        Hotel updated=hotel.get();
        if (hotelDto.getImage()!=null){
            updated.setImage(hotelDto.getImage());
        }
        updated.setName(hotelDto.getName());
        updated.setAddress(hotelDto.getAddress());
        updated.setLatitude(hotelDto.getLatitude());
        updated.setLongitude(hotelDto.getLongitude());
        updated.setWard(ward.get());
//        this.fileService.delete_HotelImg(hotel.get().getId());
//        this.fileService.upload_HotelImg(hotelDto.getThumbnail(),hotel.get().getId());
        Hotel saved = this.hotelRepository.save(updated);
        // Re-index in Elasticsearch after commit (same _id -> overwrite).
        this.eventPublisher.publishEvent(HotelsDocuments.from(saved));
        return saved;
    }
}
