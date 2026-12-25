package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqCreateDiscountDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqUpdateDiscountDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountPaginate;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.Mini_OTA.rebuild.error.exception.ForbiddenException;
import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.DiscountCrud;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class DiscountService
        extends BaseCrudService<Discounts, Long, ReqCreateDiscountDTO, ReqUpdateDiscountDTO, ResDiscountDTO, ResDiscountDTO>
        implements DiscountCrud {
    private static final long SYSTEM_HOTEL_ID = 0L;
    private static final int NAME_MAX_LENGTH = 50;

    private final DiscountRepository discountRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final HotelRepository hotelRepository;

    public DiscountService(DiscountRepository discountRepository, RoomRepository roomRepository,
                           UserRepository userRepository, HotelRepository hotelRepository) {
        super(discountRepository);
        this.discountRepository = discountRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.hotelRepository = hotelRepository;
    }

    private Long callerHotelId() {
        User caller = this.userRepository.findById(JwtUtils.getIdUserLogin())
                .orElseThrow(() -> new ForbiddenException("You are not allowed to manage discounts"));
        if (caller.getHotel() == null || caller.getHotel().getId() == null) {
            throw new ForbiddenException("You are not allowed to manage discounts");
        }
        return caller.getHotel().getId();
    }

    private static boolean isAdmin(Long callerHotelId) {
        return callerHotelId == SYSTEM_HOTEL_ID;
    }

    private static boolean sameHotel(Discounts discount, Long hotelId) {
        return discount.getHotel() != null && Objects.equals(discount.getHotel().getId(), hotelId);
    }

    @Override
    @Transactional
    public ResDiscountPaginate fetch_all(Specification<Discounts> spec, Pageable pageable, Long hotelIdFilter) {
        Long callerHotelId = callerHotelId();
        Long scopeHotelId = isAdmin(callerHotelId) ? hotelIdFilter : callerHotelId;
        Specification<Discounts> finalSpec = spec;
        if (scopeHotelId != null) {
            Specification<Discounts> byHotel = (root, query, cb) -> cb.equal(root.get("hotel").get("id"), scopeHotelId);
            finalSpec = finalSpec == null ? byHotel : finalSpec.and(byHotel);
        }
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Order.desc("startDate"), Sort.Order.desc("id")));
        Page<Discounts> page = this.discountRepository.findAll(finalSpec, sorted);

        Meta meta = new Meta();
        meta.setCurrent(pageable.getPageNumber() + 1);
        meta.setPageSize(pageable.getPageSize());
        meta.setTotalPages(page.getTotalPages());
        meta.setTotal(page.getTotalElements());

        List<ResDiscountDTO> result = new ArrayList<>();
        for (Discounts discount : page.getContent()) {
            result.add(toDTO(discount));
        }
        ResDiscountPaginate res = new ResDiscountPaginate();
        res.setMeta(meta);
        res.setResult(result);
        return res;
    }

    @Override
    protected Discounts getEntity(Long id) {
        callerHotelId();
        return this.discountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("This discount is not exist"));
    }

    @Override
    protected void validateRead(Discounts discount) {
        Long callerHotelId = callerHotelId();
        if (!isAdmin(callerHotelId) && !sameHotel(discount, callerHotelId)) {
            throw new ResourceNotFoundException("This discount is not exist");
        }
    }

    @Override
    protected Discounts toEntity(ReqCreateDiscountDTO req) {
        Long callerHotelId = callerHotelId();
        List<String> error = new ArrayList<>();

        Hotel hotel = null;
        if (isAdmin(callerHotelId)) {
            if (req.getHotelId() == null || req.getHotelId() == SYSTEM_HOTEL_ID) {
                error.add("Hotel is required");
            } else {
                hotel = this.hotelRepository.findById(req.getHotelId()).orElse(null);
                if (hotel == null) {
                    error.add("This hotel is not exist");
                }
            }
        } else {
            hotel = this.hotelRepository.getReferenceById(callerHotelId);
        }

        String name = validateFields(req.getName(), req.getDiscountValue(), req.getDiscountUnit(),
                req.getStartDate(), req.getEndDate(), req.getRoomIds(), true, error);
        Set<Room> rooms = hotel == null ? new HashSet<>() : resolveRooms(req.getRoomIds(), hotel.getId(), error);
        if (!error.isEmpty()) {
            throw new ExceptionMessageArrayList(error, true);
        }

        Discounts discount = new Discounts();
        discount.setHotel(hotel);
        discount.setName(name);
        discount.setDiscountValue(req.getDiscountValue());
        discount.setDiscountUnit(req.getDiscountUnit());
        discount.setStartDate(req.getStartDate());
        discount.setEndDate(req.getEndDate());
        discount.setActive(req.getActive() == null ? Boolean.TRUE : req.getActive());
        discount.setRooms(rooms);
        return discount;
    }

    @Override
    protected void validateUpdate(Discounts discount, ReqUpdateDiscountDTO req) {
        requireSameHotel(discount, "You are not allowed to update this discount");
    }

    @Override
    protected void updateEntity(Discounts discount, ReqUpdateDiscountDTO req) {
        List<String> error = new ArrayList<>();
        String name = validateFields(req.getName(), req.getDiscountValue(), req.getDiscountUnit(),
                req.getStartDate(), req.getEndDate(), req.getRoomIds(), false, error);
        if (req.getActive() == null) {
            error.add("Active is required");
        }
        Set<Room> rooms = discount.getHotel() == null
                ? new HashSet<>()
                : resolveRooms(req.getRoomIds(), discount.getHotel().getId(), error);
        if (discount.getHotel() == null) {
            error.add("Hotel is required");
        }
        if (!error.isEmpty()) {
            throw new ExceptionMessageArrayList(error, true);
        }

        discount.setName(name);
        discount.setDiscountValue(req.getDiscountValue());
        discount.setDiscountUnit(req.getDiscountUnit());
        discount.setStartDate(req.getStartDate());
        discount.setEndDate(req.getEndDate());
        discount.setActive(req.getActive());
        discount.getRooms().clear();
        discount.getRooms().addAll(rooms);
        discount.touch();
    }

    @Override
    protected void validateDelete(Discounts discount) {
        requireSameHotel(discount, "You are not allowed to delete this discount");
    }

    @Override
    protected void beforeDelete(Discounts discount) {
        this.discountRepository.detachFromBookingRooms(discount.getId());
        this.discountRepository.detachFromBookingRoomDiscounts(discount.getId());
    }

    @Override
    protected ResDiscountDTO toWriteResponse(Discounts discount) {
        return toDTO(discount);
    }

    @Override
    protected ResDiscountDTO toReadResponse(Discounts discount) {
        return toDTO(discount);
    }

    @Override
    public Page<ResDiscountDTO> findAll(Pageable pageable) {
        throw new UnsupportedOperationException("DiscountService.findAll(Pageable) is not supported; use fetch_all()");
    }

    private void requireSameHotel(Discounts discount, String message) {
        Long callerHotelId = callerHotelId();
        if (!isAdmin(callerHotelId) && !sameHotel(discount, callerHotelId)) {
            throw new ForbiddenException(message);
        }
    }

    private String validateFields(String rawName, BigDecimal value, DiscountUnit unit,
                                  LocalDate startDate, LocalDate endDate, List<Long> roomIds,
                                  boolean creating, List<String> error) {
        String name = rawName == null ? null : rawName.trim();
        if (name == null || name.isEmpty()) {
            error.add("Discount name is required");
        } else if (name.length() > NAME_MAX_LENGTH) {
            error.add("Discount name must be at most 50 characters");
        }

        if (unit == null) {
            error.add("Discount unit is required");
        }
        if (value == null) {
            error.add("Discount value is required");
        } else if (unit == DiscountUnit.PERCENT
                && (value.compareTo(BigDecimal.ZERO) <= 0 || value.compareTo(BigDecimal.valueOf(100)) >= 0)) {
            error.add("Discount value must be between 0 and 100");
        } else if (unit == DiscountUnit.FIXED_AMOUNT && value.compareTo(BigDecimal.ZERO) <= 0) {
            error.add("Discount value must be greater than 0");
        }

        if (startDate == null) {
            error.add("Start date is required");
        }
        if (endDate == null) {
            error.add("End date is required");
        }
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            error.add("Start date must be before or equal to end date");
        }
        if (creating && endDate != null && endDate.isBefore(DiscountPricing.today())) {
            error.add("End date must not be in the past");
        }

        if (roomIds == null) {
            error.add("Room ids are required");
        }
        return name;
    }

    private Set<Room> resolveRooms(List<Long> roomIds, Long hotelId, List<String> error) {
        Set<Room> rooms = new HashSet<>();
        if (roomIds == null || roomIds.isEmpty()) {
            return rooms;
        }
        List<Long> distinctIds = new ArrayList<>(new LinkedHashSet<>(roomIds));
        Map<Long, Room> found = new HashMap<>();
        List<Long> nonNullIds = distinctIds.stream().filter(Objects::nonNull).toList();
        for (Room room : this.roomRepository.findAllById(nonNullIds)) {
            found.put(room.getId(), room);
        }
        for (Long roomId : distinctIds) {
            Room room = roomId == null ? null : found.get(roomId);
            if (room == null || room.getHotel() == null || !Objects.equals(room.getHotel().getId(), hotelId)) {
                error.add("Room " + roomId + " does not belong to this hotel");
            } else {
                rooms.add(room);
            }
        }
        return rooms;
    }

    private ResDiscountDTO toDTO(Discounts discount) {
        ResDiscountDTO dto = new ResDiscountDTO();
        dto.setId(discount.getId());
        if (discount.getHotel() != null) {
            dto.setHotelId(discount.getHotel().getId());
            dto.setHotelName(discount.getHotel().getName());
        }
        dto.setName(discount.getName());
        dto.setDiscountValue(discount.getDiscountValue());
        dto.setDiscountUnit(discount.getDiscountUnit());
        dto.setStartDate(discount.getStartDate());
        dto.setEndDate(discount.getEndDate());
        dto.setActive(discount.getActive());
        List<Long> roomIds = new ArrayList<>();
        if (discount.getRooms() != null) {
            for (Room room : discount.getRooms()) {
                roomIds.add(room.getId());
            }
        }
        Collections.sort(roomIds);
        dto.setRoomIds(roomIds);
        dto.setCreatedAt(discount.getCreatedAt());
        dto.setUpdatedAt(discount.getUpdatedAt());
        dto.setCreatedBy(discount.getCreatedBy());
        return dto;
    }
}
