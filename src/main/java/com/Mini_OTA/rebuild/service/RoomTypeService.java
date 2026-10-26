package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomTypeDTO;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Loại phòng theo từng khách sạn. Phạm vi theo hotel của người gọi (giống
// DiscountService): hotelId = 0 (admin hệ thống) quản lý mọi khách sạn;
// owner chỉ loại phòng của đúng khách sạn mình.
@Service
public class RoomTypeService {
    private static final long SYSTEM_HOTEL_ID = 0L;

    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final AmenityRepository amenityRepository;
    private final ViewRepository viewRepository;
    private final UserRepository userRepository;

    public RoomTypeService(RoomTypeRepository roomTypeRepository, RoomRepository roomRepository,
                           HotelRepository hotelRepository, AmenityRepository amenityRepository,
                           ViewRepository viewRepository, UserRepository userRepository) {
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
        this.amenityRepository = amenityRepository;
        this.viewRepository = viewRepository;
        this.userRepository = userRepository;
    }

    // Công khai — trang khách sạn (lọc theo loại) và form phòng (chọn loại).
    // Đổ sẵn tiện nghi + hướng nhìn bằng 2 query cố định, không N+1.
    @Transactional(readOnly = true)
    public List<RoomType> listByHotel(Long hotelId) {
        if (!this.hotelRepository.existsById(hotelId)) {
            throw new NotFound("Hotel not found");
        }
        List<RoomType> types = this.roomTypeRepository.findByHotel_IdOrderByIdAsc(hotelId);
        loadCollections(types);
        return types;
    }

    @Transactional(readOnly = true)
    public RoomType fetch_id(Long id) {
        RoomType type = this.roomTypeRepository.findById(id)
                .orElseThrow(() -> new NotFound("This room type is not exist"));
        loadCollections(List.of(type));
        return type;
    }

    @Transactional
    public RoomType create(Long hotelId, ReqRoomTypeDTO req) throws ExceptMessage {
        if (hotelId == null || hotelId == SYSTEM_HOTEL_ID) {
            throw new ExceptMessage("Hotel is required");
        }
        Hotel hotel = this.hotelRepository.findById(hotelId)
                .orElseThrow(() -> new NotFound("Hotel not found"));
        assertCanManage(hotelId);

        String name = req.getRoomTypeName().trim();
        if (this.roomTypeRepository.existsByHotel_IdAndRoomTypeNameIgnoreCase(hotelId, name)) {
            throw new Confict("Room type \"" + name + "\" already exists in this hotel");
        }
        RoomType type = new RoomType();
        type.setHotel(hotel);
        apply(type, req, name);
        return this.roomTypeRepository.save(type);
    }

    @Transactional
    public RoomType update(Long id, ReqRoomTypeDTO req) {
        RoomType type = this.roomTypeRepository.findById(id)
                .orElseThrow(() -> new NotFound("This room type is not exist"));
        Long hotelId = type.getHotelId();
        assertCanManage(hotelId);

        String name = req.getRoomTypeName().trim();
        if (this.roomTypeRepository.existsByHotel_IdAndRoomTypeNameIgnoreCaseAndIdNot(hotelId, name, id)) {
            throw new Confict("Room type \"" + name + "\" already exists in this hotel");
        }
        apply(type, req, name);
        return this.roomTypeRepository.save(type);
    }

    // Còn phòng thuộc loại này -> 409, KHÔNG xoá luôn các phòng (đổi loại hoặc
    // xoá phòng trước). Bảng nối tiện nghi/hướng nhìn do RoomType sở hữu nên
    // Hibernate tự xoá theo.
    @Transactional
    public void delete(Long id) {
        RoomType type = this.roomTypeRepository.findById(id)
                .orElseThrow(() -> new NotFound("This room type is not exist"));
        assertCanManage(type.getHotelId());
        long rooms = this.roomRepository.countByRoomType_Id(id);
        if (rooms > 0) {
            throw new Confict("This room type still has " + rooms + " room(s) — move them to another type or delete them first");
        }
        this.roomTypeRepository.delete(type);
    }

    // Loại phòng không tồn tại / của hotel khác -> 400 — dùng khi tạo/sửa phòng.
    public RoomType requireTypeOfHotel(Long roomTypeId, Long hotelId) throws ExceptMessage {
        RoomType type = this.roomTypeRepository.findById(roomTypeId)
                .orElseThrow(() -> new ExceptMessage("Room type not found"));
        if (!hotelId.equals(type.getHotelId())) {
            throw new ExceptMessage("Room type does not belong to this hotel");
        }
        return type;
    }

    private void apply(RoomType type, ReqRoomTypeDTO req, String name) {
        List<Long> amenityIds = distinct(req.getAmenityIds());
        List<Long> viewIds = distinct(req.getViewIds());
        List<Amenities> amenities = this.amenityRepository.findAllById(amenityIds);
        List<View> views = this.viewRepository.findAllById(viewIds);
        List<String> errors = new ArrayList<>();
        if (amenities.size() != amenityIds.size()) errors.add("Some amenities are not found");
        if (views.size() != viewIds.size()) errors.add("Some views are not found");
        if (!errors.isEmpty()) throw new ExceptionMessageArrayList(errors);

        type.setRoomTypeName(name);
        type.setCapacity(req.getCapacity());
        type.setAllowSmoking(Boolean.TRUE.equals(req.getAllowSmoking()));
        type.setAllowPets(Boolean.TRUE.equals(req.getAllowPets()));
        type.setCancellationPolicy(Boolean.TRUE.equals(req.getCancellationPolicy()));
        type.setAmenities(new ArrayList<>(amenities));
        type.setViews(new ArrayList<>(views));
    }

    private void loadCollections(List<RoomType> types) {
        if (types.isEmpty()) return;
        List<Long> ids = types.stream().map(RoomType::getId).toList();
        this.roomTypeRepository.fetchAmenities(ids);
        this.roomTypeRepository.fetchViews(ids);
    }

    private static List<Long> distinct(List<Long> ids) {
        if (ids == null) return List.of();
        Set<Long> seen = new HashSet<>();
        return ids.stream().filter(id -> id != null && seen.add(id)).toList();
    }

    private void assertCanManage(Long hotelId) {
        Hotel callerHotel = this.userRepository.findById(JwtUtils.getIdUserLogin())
                .map(User::getHotel)
                .orElse(null);
        if (callerHotel == null) {
            throw new Forbidden("You are not allowed to manage room types");
        }
        if (callerHotel.getId() != SYSTEM_HOTEL_ID && !callerHotel.getId().equals(hotelId)) {
            throw new Forbidden("You are not allowed to manage room types of this hotel");
        }
    }
}
