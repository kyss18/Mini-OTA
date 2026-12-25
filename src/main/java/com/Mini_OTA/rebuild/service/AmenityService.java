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

    @Override
    protected Amenities getEntity(Long id) {
        return this.amenityRepository.findDetail(id)
                .orElseThrow(() -> new ResourceNotFoundException("Amenity not exist"));
    }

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

    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("AmenityService.delete(id) is not supported; use deleteAndDetach(id)");
    }

    private static AmenityScope createScope(ReqCreateAmenityDTO req) {
        return req.getScope() == null ? AmenityScope.ROOM : req.getScope();
    }

    private static AmenityScope updateScope(Amenities amenities, ReqUpdateAmenityDTO req) {
        return req.getScope() == null ? amenities.getScope() : req.getScope();
    }

    @Override
    public List<Amenities> get_all(AmenityScope scope){
        return scope == null ? this.amenityRepository.findAll() : this.amenityRepository.findByScope(scope);
    }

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
