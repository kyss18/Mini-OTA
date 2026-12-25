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
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.RoomTypeCrud;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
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
public class RoomTypeService
        extends BaseCrudService<RoomType, Long, ReqRoomTypeDTO, ReqRoomTypeDTO, ResRoomTypeDTO, ResRoomTypeDTO>
        implements RoomTypeCrud {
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
        super(roomTypeRepository);
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.amenityRepository = amenityRepository;
        this.hotelRepository = hotelRepository;
        this.roomService = roomService;
        this.mediaService = mediaService;
        this.currentUserHotel = currentUserHotel;
    }

    // ===================== Manager (BaseCrudService hooks) =====================
    // POST   /api/manager/room-types       -> create   (inherited)
    // PUT    /api/manager/room-types/{id}  -> update   — full replace (amenityIds
    //                                         replaces the whole set); OVERRIDDEN to recalculate
    //                                         averagePrice only when the price changed.
    // DELETE /api/manager/room-types/{id}  -> delete   (inherited) — 409 while rooms/bookings remain.
    // GET    /api/manager/room-types/{id}  -> findById (inherited)

    // Scoped to the caller's hotel: another hotel's room type -> 404 (no data leak).
    @Override
    protected RoomType getEntity(Long id) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        return this.roomTypeRepository.findByIdAndHotelId(id, hotelId)
                .orElseThrow(() -> new NotFound("Room type not found"));
    }

    // Hotel comes from the logged-in manager (never from the request); resolved once, then
    // name check (409) -> amenities (400), same order as before.
    @Override
    protected RoomType toEntity(ReqRoomTypeDTO req) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        if (this.roomTypeRepository.existsByHotelIdAndNameIgnoreCase(hotelId, req.getName())) {
            throw new Confict("Room type " + req.getName() + " already exists in this hotel");
        }
        Set<Amenities> amenities = resolveRoomAmenities(req.getAmenityIds());
        RoomType roomType = new RoomType();
        roomType.setHotel(this.hotelRepository.getReferenceById(hotelId));
        applyFields(roomType, req, amenities);
        return roomType;
    }

    // A new room type recalculates the hotel's averagePrice.
    @Override
    protected void afterCreate(RoomType roomType) {
        this.roomService.recalculateAveragePrice(roomType.getHotel().getId());
    }

    // OVERRIDES the template: averagePrice is recalculated only when the price really changed
    // (compareTo: 1500000 and 1500000.00 are the same price) — hooks cannot see the old price.
    @Override
    @Transactional
    public ResRoomTypeDTO update(Long id, ReqRoomTypeDTO req) {
        RoomType roomType = getEntity(id);
        validateUpdate(roomType, req);
        BigDecimal oldPrice = roomType.getPrice();
        updateEntity(roomType, req);
        boolean priceChanged = oldPrice == null || oldPrice.compareTo(roomType.getPrice()) != 0;
        RoomType saved = this.roomTypeRepository.save(roomType);
        if (priceChanged) {
            this.roomService.recalculateAveragePrice(saved.getHotel().getId());
        }
        return toWriteResponse(saved);
    }

    @Override
    protected void validateUpdate(RoomType roomType, ReqRoomTypeDTO req) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        if (this.roomTypeRepository.existsByHotelIdAndNameIgnoreCaseAndIdNot(hotelId, req.getName(), roomType.getId())) {
            throw new Confict("Room type " + req.getName() + " already exists in this hotel");
        }
    }

    @Override
    protected void updateEntity(RoomType roomType, ReqRoomTypeDTO req) {
        applyFields(roomType, req, resolveRoomAmenities(req.getAmenityIds()));
    }

    // Still has rooms or bookings -> 409 listing every reason; nothing is cascaded.
    @Override
    protected void validateDelete(RoomType roomType) {
        Long id = roomType.getId();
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
    }

    // Deletable -> drop its thumbnail media too.
    @Override
    protected void beforeDelete(RoomType roomType) {
        this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, roomType.getId());
    }

    @Override
    protected void afterDelete(RoomType roomType) {
        this.roomService.recalculateAveragePrice(roomType.getHotel().getId());
    }

    @Override
    protected ResRoomTypeDTO toWriteResponse(RoomType roomType) {
        return toDTO(roomType);
    }

    @Override
    protected ResRoomTypeDTO toReadResponse(RoomType roomType) {
        return toDTO(roomType);
    }

    // Unscoped paging would list every hotel's room types — use getMine().
    @Override
    public Page<ResRoomTypeDTO> findAll(Pageable pageable) {
        throw new UnsupportedOperationException("RoomTypeService.findAll(Pageable) is not supported; use getMine()");
    }

    // GET /api/manager/room-types — loại phòng của hotel đang quản lý.
    @Override
    @Transactional
    public List<ResRoomTypeDTO> getMine() {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        return this.roomService.toRoomTypeDTOs(this.roomTypeRepository.findByHotelIdOrderByIdAsc(hotelId), null, null);
    }

    // ===================== Công khai =====================

    // GET /api/v1/hotels/{id}/room-types?checkIn&checkOut — availableRooms chỉ
    // có khi gửi đủ cả 2 ngày; gửi 1 ngày hoặc checkOut <= checkIn -> 400.
    @Override
    @Transactional
    public List<ResRoomTypeDTO> getByHotel(Long hotelId, LocalDate checkIn, LocalDate checkOut) {
        validateDates(checkIn, checkOut);
        if (!this.hotelRepository.existsById(hotelId)) {
            throw new NotFound("Hotel not found");
        }
        return this.roomService.toRoomTypeDTOs(this.roomTypeRepository.findByHotelIdOrderByIdAsc(hotelId), checkIn, checkOut);
    }

    // GET /api/v1/room-types/{id}?checkIn&checkOut
    @Override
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
    }

    private ResRoomTypeDTO toDTO(RoomType roomType) {
        return this.roomService.toRoomTypeDTOs(List.of(roomType), null, null).get(0);
    }
}
