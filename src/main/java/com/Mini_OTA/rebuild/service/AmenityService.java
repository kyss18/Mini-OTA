package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqCreateAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqUpdateAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqHotelAmenitiesDTO;
import com.Mini_OTA.rebuild.domain.response.Amenity.ResAmenityDTO;
import com.Mini_OTA.rebuild.repository.AmenityRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.AmenityCrud;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.*;

// Tiện nghi có scope HOTEL | ROOM. Chỉ ADMIN CRUD (permission AMENITY_*);
// manager chỉ gán: tiện nghi ROOM cho loại phòng (RoomTypeService) và tiện
// nghi HOTEL cho hotel của mình (setHotelAmenities). Tên được trim và duy
// nhất trong cùng scope, không phân biệt hoa thường (" Wifi " trùng "wifi").
@Service
public class AmenityService
        extends BaseCrudService<Amenities, Long, ReqCreateAmenityDTO, ReqUpdateAmenityDTO, Amenities, Amenities>
        implements AmenityCrud {
    private final AmenityRepository amenityRepository;
    private final HotelRepository hotelRepository;
    private final CurrentUserHotel currentUserHotel;

    public AmenityService(AmenityRepository amenityRepository, HotelRepository hotelRepository,
                          CurrentUserHotel currentUserHotel) {
        super(amenityRepository);
        this.amenityRepository = amenityRepository;
        this.hotelRepository = hotelRepository;
        this.currentUserHotel = currentUserHotel;
    }

    // ===================== BaseCrudService hooks =====================
    // POST   /v1/amenity      -> create   (inherited)
    // PUT    /v1/amenity      -> update(req.getId(), req) (inherited)
    // DELETE /v1/amenity/{id} -> deleteAndDetach (inherited delete(id) is BLOCKED)

    // Fetches roomTypes/hotels too (needed by the scope-change check and by deleteAndDetach).
    @Override
    protected Amenities getEntity(Long id) {
        return this.amenityRepository.findDetail(id)
                .orElseThrow(() -> new ResourceNotFoundException("Amenity not exist"));
    }

    // Trimmed name unique within the scope (case-insensitive) -> else 409. scope null = ROOM.
    @Override
    protected void validateCreate(ReqCreateAmenityDTO req) {
        String name = req.getName().trim();
        AmenityScope scope = createScope(req);
        if (this.amenityRepository.existsByNameIgnoreCaseAndScope(name, scope)) {
            throw new Confict("Amenity " + name + " already exists in scope " + scope);
        }
    }

    @Override
    protected Amenities toEntity(ReqCreateAmenityDTO req) {
        Amenities amenities = new Amenities();
        amenities.setName(req.getName().trim());
        amenities.setIcon(req.getIcon().trim());
        amenities.setScope(createScope(req));
        return amenities;
    }

    // Changing the scope of an amenity in use -> 409 (a ROOM amenity must never sit in
    // hotel_amenities or vice versa); name taken by another amenity of the scope -> 409.
    @Override
    protected void validateUpdate(Amenities amenities, ReqUpdateAmenityDTO req) {
        String name = req.getName().trim();
        AmenityScope scope = updateScope(amenities, req);
        if (scope != amenities.getScope()
                && (!amenities.getRoomTypes().isEmpty() || !amenities.getHotels().isEmpty())) {
            throw new Confict("Amenity is in use; remove it from room types/hotels before changing its scope");
        }
        if (this.amenityRepository.existsByNameIgnoreCaseAndScopeAndIdNot(name, scope, amenities.getId())) {
            throw new Confict("Amenity " + name + " already exists in scope " + scope);
        }
    }

    // scope null = keep the current scope.
    @Override
    protected void updateEntity(Amenities amenities, ReqUpdateAmenityDTO req) {
        AmenityScope scope = updateScope(amenities, req);
        amenities.setName(req.getName().trim());
        amenities.setIcon(req.getIcon().trim());
        amenities.setScope(scope);
    }

    @Override
    protected Amenities toWriteResponse(Amenities amenities) {
        return amenities;
    }

    @Override
    protected Amenities toReadResponse(Amenities amenities) {
        return amenities;
    }

    // BLOCKED: the amenity must be detached first — use deleteAndDetach(id).
    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("AmenityService.delete(id) is not supported; use deleteAndDetach(id)");
    }

    // findAll(Pageable) stays the inherited default: amenities are public data (GET
    // /v1/amenity is open to guests), so plain paging leaks nothing.

    private static AmenityScope createScope(ReqCreateAmenityDTO req) {
        return req.getScope() == null ? AmenityScope.ROOM : req.getScope();
    }

    private static AmenityScope updateScope(Amenities amenities, ReqUpdateAmenityDTO req) {
        return req.getScope() == null ? amenities.getScope() : req.getScope();
    }

    // scope null = tất cả
    @Override
    public List<Amenities> get_all(AmenityScope scope){
        return scope == null ? this.amenityRepository.findAll() : this.amenityRepository.findByScope(scope);
    }

    // Tạo hàng loạt — tên đã tồn tại trong cùng scope (kể cả trùng ngay trong
    // danh sách gửi lên) thì bỏ qua, không báo lỗi (giữ hành vi cũ).
    @Override
    @Transactional
    public List<Amenities> create(List<ReqCreateAmenityDTO> reqCreateAmenityDTO) {
        List<Amenities> listAmenities = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ReqCreateAmenityDTO amenity : reqCreateAmenityDTO) {
            if (amenity.getName() == null || amenity.getName().isBlank()
                    || amenity.getIcon() == null || amenity.getIcon().isBlank()) {
                continue;
            }
            String nameDTO = amenity.getName().trim();
            AmenityScope scope = createScope(amenity);
            String key = scope + "|" + nameDTO.toLowerCase(Locale.ROOT);
            if (!seen.add(key) || this.amenityRepository.existsByNameIgnoreCaseAndScope(nameDTO, scope)) {
                continue;
            }
            listAmenities.add(this.amenityRepository.save(toEntity(amenity)));
        }
        return listAmenities;
    }

    // Gỡ tiện nghi khỏi mọi loại phòng / hotel đang dùng rồi xoá. Trả về id
    // các loại phòng và hotel bị gỡ.
    @Override
    @Transactional
    public Map<String, List<Long>> deleteAndDetach(Long id) {
        Amenities amenities = getEntity(id);
        List<Long> roomTypeIds = new ArrayList<>();
        for (RoomType roomType : amenities.getRoomTypes()) {
            roomType.getAmenities().remove(amenities);
            roomTypeIds.add(roomType.getId());
        }
        List<Long> hotelIds = new ArrayList<>();
        for (Hotel hotel : amenities.getHotels()) {
            hotel.getAmenities().remove(amenities);
            hotelIds.add(hotel.getId());
        }
        this.amenityRepository.delete(amenities);
        Map<String, List<Long>> result = new LinkedHashMap<>();
        result.put("roomTypeIds", roomTypeIds);
        result.put("hotelIds", hotelIds);
        return result;
    }

    // PUT /api/manager/hotel/amenities — thay toàn bộ tiện nghi của hotel đang
    // quản lý (hotel lấy từ user đăng nhập). Chỉ scope = HOTEL; id lạ / sai scope -> 400.
    @Override
    @Transactional
    public List<ResAmenityDTO> setHotelAmenities(ReqHotelAmenitiesDTO req) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        List<Long> ids = req.getAmenityIds();
        Set<Amenities> amenities = new HashSet<>();
        if (ids != null && !ids.isEmpty()) {
            List<Amenities> found = this.amenityRepository.findByIdInAndScope(ids, AmenityScope.HOTEL);
            Set<Long> foundIds = new HashSet<>();
            for (Amenities amenity : found) {
                foundIds.add(amenity.getId());
            }
            List<Long> invalid = ids.stream().filter(id -> !foundIds.contains(id)).toList();
            if (!invalid.isEmpty()) {
                throw new ExceptionMessageArrayList(List.of("Invalid hotel amenity ids (not found or not HOTEL scope): " + invalid));
            }
            amenities.addAll(found);
        }
        Hotel hotel = this.hotelRepository.findById(hotelId)
                .orElseThrow(() -> new NotFound("Hotel not found"));
        hotel.getAmenities().clear();
        hotel.getAmenities().addAll(amenities);
        this.hotelRepository.save(hotel);
        return amenities.stream()
                .sorted(Comparator.comparing(Amenities::getId))
                .map(ResAmenityDTO::from)
                .toList();
    }
}
