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
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.*;

// Tiện nghi có scope HOTEL | ROOM. Chỉ ADMIN CRUD (permission AMENITY_*);
// manager chỉ gán: tiện nghi ROOM cho loại phòng (RoomTypeService) và tiện
// nghi HOTEL cho hotel của mình (setHotelAmenities). Tên được trim và duy
// nhất trong cùng scope, không phân biệt hoa thường (" Wifi " trùng "wifi").
@Service
public class AmenityService {
    private final AmenityRepository amenityRepository;
    private final HotelRepository hotelRepository;
    private final CurrentUserHotel currentUserHotel;

    public AmenityService(AmenityRepository amenityRepository, HotelRepository hotelRepository,
                          CurrentUserHotel currentUserHotel) {
        this.amenityRepository = amenityRepository;
        this.hotelRepository = hotelRepository;
        this.currentUserHotel = currentUserHotel;
    }

    // scope null = tất cả
    public List<Amenities> get_all(AmenityScope scope){
        return scope == null ? this.amenityRepository.findAll() : this.amenityRepository.findByScope(scope);
    }

    public Amenities create(ReqCreateAmenityDTO reqCreateAmenityDTO) throws ExceptMessage {
        String nameDTO = reqCreateAmenityDTO.getName().trim();
        String iconDTO = reqCreateAmenityDTO.getIcon().trim();
        AmenityScope scope = reqCreateAmenityDTO.getScope() == null ? AmenityScope.ROOM : reqCreateAmenityDTO.getScope();
        if (this.amenityRepository.existsByNameIgnoreCaseAndScope(nameDTO, scope)) {
            throw new Confict("Amenity " + nameDTO + " already exists in scope " + scope);
        }
        Amenities amenities = new Amenities();
        amenities.setName(nameDTO);
        amenities.setIcon(iconDTO);
        amenities.setScope(scope);
        return this.amenityRepository.save(amenities);
    }

    // Tạo hàng loạt — tên đã tồn tại trong cùng scope (kể cả trùng ngay trong
    // danh sách gửi lên) thì bỏ qua, không báo lỗi (giữ hành vi cũ).
    @Transactional
    public List<Amenities> create(List<ReqCreateAmenityDTO> reqCreateAmenityDTO) throws ExceptMessage {
        List<Amenities> listAmenities = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ReqCreateAmenityDTO amenity : reqCreateAmenityDTO) {
            if (amenity.getName() == null || amenity.getName().isBlank()
                    || amenity.getIcon() == null || amenity.getIcon().isBlank()) {
                continue;
            }
            String nameDTO = amenity.getName().trim();
            AmenityScope scope = amenity.getScope() == null ? AmenityScope.ROOM : amenity.getScope();
            String key = scope + "|" + nameDTO.toLowerCase(Locale.ROOT);
            if (!seen.add(key) || this.amenityRepository.existsByNameIgnoreCaseAndScope(nameDTO, scope)) {
                continue;
            }
            Amenities amenities = new Amenities();
            amenities.setName(nameDTO);
            amenities.setIcon(amenity.getIcon().trim());
            amenities.setScope(scope);
            listAmenities.add(this.amenityRepository.save(amenities));
        }
        return listAmenities;
    }

    // Gỡ tiện nghi khỏi mọi loại phòng / hotel đang dùng rồi xoá. Trả về id
    // các loại phòng và hotel bị gỡ.
    @Transactional
    public Map<String, List<Long>> delete(Long id) throws ExceptMessage {
        Amenities amenities = this.amenityRepository
                .findDetail(id)
                .orElseThrow(() -> new NotFound("Amenity not exist"));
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

    // Đổi scope của tiện nghi đang được gán -> 409 (tránh tiện nghi ROOM nằm ở
    // hotel_amenities hoặc ngược lại).
    @Transactional
    public Amenities update(ReqUpdateAmenityDTO reqUpdateAmenityDTO) throws ExceptMessage{
        Amenities amenities = this.amenityRepository.findDetail(reqUpdateAmenityDTO.getId())
                .orElseThrow(() -> new NotFound("Amenity not exist"));

        String nameDTO = reqUpdateAmenityDTO.getName().trim();
        String iconDTO = reqUpdateAmenityDTO.getIcon().trim();
        AmenityScope scope = reqUpdateAmenityDTO.getScope() == null ? amenities.getScope() : reqUpdateAmenityDTO.getScope();
        if (scope != amenities.getScope()
                && (!amenities.getRoomTypes().isEmpty() || !amenities.getHotels().isEmpty())) {
            throw new Confict("Amenity is in use; remove it from room types/hotels before changing its scope");
        }
        if (this.amenityRepository.existsByNameIgnoreCaseAndScopeAndIdNot(nameDTO, scope, amenities.getId())) {
            throw new Confict("Amenity " + nameDTO + " already exists in scope " + scope);
        }
        amenities.setName(nameDTO);
        amenities.setIcon(iconDTO);
        amenities.setScope(scope);
        return this.amenityRepository.save(amenities);
    }

    // PUT /api/manager/hotel/amenities — thay toàn bộ tiện nghi của hotel đang
    // quản lý (hotel lấy từ user đăng nhập). Chỉ scope = HOTEL; id lạ / sai scope -> 400.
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
