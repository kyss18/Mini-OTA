package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.RoomType.ReqRoomTypeDTO;
import com.Mini_OTA.rebuild.domain.response.RoomType.ResRoomTypeDTO;
import com.Mini_OTA.rebuild.repository.AmenityRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

// Loại phòng thuộc 1 hotel (docs/modules/Room/RemakeRelationship.md,
// docs/modules/Room/RemakeRelationshipApi.md mục 1).
//  - Manager: CRUD loại phòng của hotel mình (hotel lấy từ user đang đăng nhập,
//    KHÔNG BAO GIỜ từ request). Loại phòng của hotel khác -> 404 (không lộ dữ liệu).
//  - Công khai: danh sách loại phòng của 1 hotel (kèm số phòng trống khi có
//    checkIn/checkOut) và chi tiết 1 loại phòng.
// Hotel.averagePrice tính lại khi tạo / đổi giá / xoá loại phòng.
@Service
public class RoomTypeService {
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final AmenityRepository amenityRepository;
    private final HotelRepository hotelRepository;
    private final RoomService roomService;
    private final MediaService mediaService;
    private final CurrentUserHotel currentUserHotel;

    public RoomTypeService(RoomTypeRepository roomTypeRepository, RoomRepository roomRepository,
                           AmenityRepository amenityRepository, HotelRepository hotelRepository,
                           RoomService roomService, MediaService mediaService, CurrentUserHotel currentUserHotel) {
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.amenityRepository = amenityRepository;
        this.hotelRepository = hotelRepository;
        this.roomService = roomService;
        this.mediaService = mediaService;
        this.currentUserHotel = currentUserHotel;
    }

    // ===================== Manager =====================

    // POST /api/manager/room-types
    @Transactional
    public ResRoomTypeDTO create(ReqRoomTypeDTO req) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        if (this.roomTypeRepository.existsByHotelIdAndNameIgnoreCase(hotelId, req.getName())) {
            throw new Confict("Room type " + req.getName() + " already exists in this hotel");
        }
        Set<Amenities> amenities = resolveRoomAmenities(req.getAmenityIds());

        RoomType roomType = new RoomType();
        roomType.setHotel(this.hotelRepository.getReferenceById(hotelId));
        applyFields(roomType, req, amenities);
        RoomType saved = this.roomTypeRepository.save(roomType);
        this.roomService.recalculateAveragePrice(hotelId);
        return toDTO(saved);
    }

    // PUT /api/manager/room-types/{id} — thay toàn bộ (images + amenityIds thay
    // cả tập). Đổi giá -> tính lại averagePrice.
    @Transactional
    public ResRoomTypeDTO update(Long id, ReqRoomTypeDTO req) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        RoomType roomType = this.roomTypeRepository.findByIdAndHotelId(id, hotelId)
                .orElseThrow(() -> new NotFound("Room type not found"));
        if (this.roomTypeRepository.existsByHotelIdAndNameIgnoreCaseAndIdNot(hotelId, req.getName(), id)) {
            throw new Confict("Room type " + req.getName() + " already exists in this hotel");
        }
        Set<Amenities> amenities = resolveRoomAmenities(req.getAmenityIds());

        // compareTo thay vì equals: 1500000 và 1500000.00 là cùng 1 giá.
        boolean priceChanged = roomType.getPrice() == null || roomType.getPrice().compareTo(req.getPrice()) != 0;
        applyFields(roomType, req, amenities);
        RoomType saved = this.roomTypeRepository.save(roomType);
        if (priceChanged) {
            this.roomService.recalculateAveragePrice(hotelId);
        }
        return toDTO(saved);
    }

    // DELETE /api/manager/room-types/{id} — còn phòng hoặc booking -> 409, không
    // cascade xoá gì. Xoá được thì dọn luôn thumbnail media của loại phòng.
    @Transactional
    public void delete(Long id) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        RoomType roomType = this.roomTypeRepository.findByIdAndHotelId(id, hotelId)
                .orElseThrow(() -> new NotFound("Room type not found"));
        List<String> errors = new ArrayList<>();
        long rooms = this.roomRepository.countByRoomTypeId(id);
        if (rooms > 0) {
            errors.add("Room type still has " + rooms + " room(s)");
        }
        long bookings = this.roomTypeRepository.countBookingsByRoomTypeId(id);
        if (bookings > 0) {
            errors.add("Room type still has " + bookings + " booking(s)");
        }
        if (!errors.isEmpty()) {
            throw new Confict(errors);
        }
        this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, id);
        this.roomTypeRepository.delete(roomType);
        this.roomTypeRepository.flush();
        this.roomService.recalculateAveragePrice(hotelId);
    }

    // GET /api/manager/room-types — loại phòng của hotel đang quản lý.
    @Transactional
    public List<ResRoomTypeDTO> getMine() {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        return this.roomService.toRoomTypeDTOs(this.roomTypeRepository.findByHotelIdOrderByIdAsc(hotelId), null, null);
    }

    // GET /api/manager/room-types/{id}
    @Transactional
    public ResRoomTypeDTO getMineById(Long id) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        RoomType roomType = this.roomTypeRepository.findByIdAndHotelId(id, hotelId)
                .orElseThrow(() -> new NotFound("Room type not found"));
        return toDTO(roomType);
    }

    // ===================== Công khai =====================

    // GET /api/v1/hotels/{id}/room-types?checkIn&checkOut — availableRooms chỉ
    // có khi gửi đủ cả 2 ngày; gửi 1 ngày hoặc checkOut <= checkIn -> 400.
    @Transactional
    public List<ResRoomTypeDTO> getByHotel(Long hotelId, LocalDate checkIn, LocalDate checkOut) {
        validateDates(checkIn, checkOut);
        if (!this.hotelRepository.existsById(hotelId)) {
            throw new NotFound("Hotel not found");
        }
        return this.roomService.toRoomTypeDTOs(this.roomTypeRepository.findByHotelIdOrderByIdAsc(hotelId), checkIn, checkOut);
    }

    // GET /api/v1/room-types/{id}?checkIn&checkOut
    @Transactional
    public ResRoomTypeDTO getDetail(Long id, LocalDate checkIn, LocalDate checkOut) {
        validateDates(checkIn, checkOut);
        RoomType roomType = this.roomTypeRepository.findById(id)
                .orElseThrow(() -> new NotFound("Room type not found"));
        return this.roomService.toRoomTypeDTOs(List.of(roomType), checkIn, checkOut).get(0);
    }

    // ===================== Helpers =====================

    private static void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if ((checkIn == null) != (checkOut == null)) {
            throw new ExceptionMessageArrayList(List.of("checkIn and checkOut must be provided together"));
        }
        if (checkIn != null && !checkOut.isAfter(checkIn)) {
            throw new ExceptionMessageArrayList(List.of("checkOut must be after checkIn"));
        }
    }

    // Chỉ tiện nghi scope = ROOM; id không tồn tại hoặc sai scope -> 400 nêu rõ id.
    private Set<Amenities> resolveRoomAmenities(List<Long> amenityIds) {
        if (amenityIds == null || amenityIds.isEmpty()) {
            return new HashSet<>();
        }
        List<Amenities> found = this.amenityRepository.findByIdInAndScope(amenityIds, AmenityScope.ROOM);
        Set<Long> foundIds = new HashSet<>();
        for (Amenities amenity : found) {
            foundIds.add(amenity.getId());
        }
        List<Long> invalid = amenityIds.stream().filter(id -> !foundIds.contains(id)).toList();
        if (!invalid.isEmpty()) {
            throw new ExceptionMessageArrayList(List.of("Invalid room amenity ids (not found or not ROOM scope): " + invalid));
        }
        return new HashSet<>(found);
    }

    // Gán toàn bộ field từ body (thay hẳn — PUT là full replace). Boolean null = false.
    private static void applyFields(RoomType roomType, ReqRoomTypeDTO req, Set<Amenities> amenities) {
        roomType.setName(req.getName());
        roomType.setPrice(req.getPrice());
        roomType.setCapacity(req.getCapacity());
        roomType.setAllowSmoking(Boolean.TRUE.equals(req.getAllowSmoking()));
        roomType.setAllowPets(Boolean.TRUE.equals(req.getAllowPets()));
        roomType.setCancellationPolicy(Boolean.TRUE.equals(req.getCancellationPolicy()));
        roomType.setDescription(req.getDescription());
        roomType.setThumbnail(req.getThumbnail());

        roomType.getAmenities().clear();
        roomType.getAmenities().addAll(amenities);

        // orphanRemoval xoá các ảnh cũ; ảnh mới giữ đúng thứ tự trong body.
        roomType.getImages().clear();
        for (String url : req.getImages()) {
            RoomTypeImage image = new RoomTypeImage();
            image.setImage(url);
            image.setRoomType(roomType);
            roomType.getImages().add(image);
        }
    }

    private ResRoomTypeDTO toDTO(RoomType roomType) {
        return this.roomService.toRoomTypeDTOs(List.of(roomType), null, null).get(0);
    }
}
