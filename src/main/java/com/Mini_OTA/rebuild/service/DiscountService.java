package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqDiscountDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountPaginate;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

// CRUD khuyến mãi theo hotel (wen-go/docs/DISCOUNT_API.md mục 1 + 3). Phạm vi theo hotel
// của người gọi: hotelId = 0 (admin hệ thống) thấy/sửa mọi discount; owner/staff chỉ
// discount của đúng hotel mình — hotelId trong body của họ bị bỏ qua.
@Service
public class DiscountService {
    private static final long SYSTEM_HOTEL_ID = 0L;

    private final DiscountRepository discountRepository;
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final UserRepository userRepository;

    public DiscountService(DiscountRepository discountRepository, RoomRepository roomRepository,
                           HotelRepository hotelRepository, UserRepository userRepository) {
        this.discountRepository = discountRepository;
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ResDiscountPaginate fetch_all(Specification<Discounts> spec, Pageable pageable, Long hotelIdFilter) throws Forbidden {
        Long callerHotelId = callerHotelId();
        Long scopeHotelId = callerHotelId == SYSTEM_HOTEL_ID ? hotelIdFilter : callerHotelId;
        Specification<Discounts> finalSpec = Specification.where(spec);
        if (scopeHotelId != null) {
            finalSpec = finalSpec.and((root, query, cb) -> cb.equal(root.get("hotel").get("id"), scopeHotelId));
        }
        // Mới nhất lên đầu, bỏ qua sort FE gửi (đặc tả mục 3.1).
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "startDate").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Discounts> page = this.discountRepository.findAll(finalSpec, sorted);

        Meta meta = new Meta();
        meta.setCurrent(pageable.getPageNumber() + 1);
        meta.setPageSize(pageable.getPageSize());
        meta.setTotal(page.getTotalElements());
        meta.setTotalPages(page.getTotalPages());
        ResDiscountPaginate res = new ResDiscountPaginate();
        res.setMeta(meta);
        res.setResult(page.getContent().stream().map(ResDiscountDTO::from).toList());
        return res;
    }

    // Discount của hotel khác -> 404, không để lộ là có tồn tại (đặc tả mục 3.2).
    @Transactional
    public ResDiscountDTO fetch_id(Long id) throws Forbidden, NotFound {
        Discounts discount = this.discountRepository.findById(id)
                .orElseThrow(() -> new NotFound("This discount is not exist"));
        if (!canManage(discount, callerHotelId())) {
            throw new NotFound("This discount is not exist");
        }
        return ResDiscountDTO.from(discount);
    }

    @Transactional
    public ResDiscountDTO create(ReqDiscountDTO req) throws Forbidden {
        Long callerHotelId = callerHotelId();
        List<String> errors = new ArrayList<>();
        Hotel hotel = null;
        if (callerHotelId == SYSTEM_HOTEL_ID) {
            if (req.getHotelId() == null || req.getHotelId() == SYSTEM_HOTEL_ID) {
                errors.add("Hotel is required");
            } else {
                hotel = this.hotelRepository.findById(req.getHotelId()).orElse(null);
                if (hotel == null) errors.add("This hotel is not exist");
            }
        } else {
            hotel = this.hotelRepository.getReferenceById(callerHotelId);
        }
        if (req.getEndDate() != null && req.getEndDate().isBefore(LocalDate.now())) {
            errors.add("End date must not be in the past");
        }
        validateValueAndDates(req, errors);
        Set<Room> rooms = hotel == null ? Set.of() : resolveRooms(req.getRoomIds(), hotel.getId(), errors);
        if (!errors.isEmpty()) {
            throw new ExceptionMessageArrayList(errors);
        }

        Discounts discount = new Discounts();
        discount.setHotel(hotel);
        apply(discount, req, rooms);
        return ResDiscountDTO.from(this.discountRepository.saveAndFlush(discount));
    }

    @Transactional
    public ResDiscountDTO update(Long id, ReqDiscountDTO req) throws Forbidden, NotFound {
        Discounts discount = this.discountRepository.findById(id)
                .orElseThrow(() -> new NotFound("This discount is not exist"));
        if (!canManage(discount, callerHotelId())) {
            throw new Forbidden("You are not allowed to update this discount");
        }
        List<String> errors = new ArrayList<>();
        validateValueAndDates(req, errors);
        Set<Room> rooms = resolveRooms(req.getRoomIds(), discount.getHotel().getId(), errors);
        if (!errors.isEmpty()) {
            throw new ExceptionMessageArrayList(errors);
        }
        apply(discount, req, rooms);
        return ResDiscountDTO.from(this.discountRepository.saveAndFlush(discount));
    }

    @Transactional
    public void delete(Long id) throws Forbidden, NotFound {
        Discounts discount = this.discountRepository.findById(id)
                .orElseThrow(() -> new NotFound("This discount is not exist"));
        if (!canManage(discount, callerHotelId())) {
            throw new Forbidden("You are not allowed to delete this discount");
        }
        this.discountRepository.delete(discount);
    }

    private void apply(Discounts discount, ReqDiscountDTO req, Set<Room> rooms) {
        discount.setName(req.getName().trim());
        discount.setDiscountValue(req.getDiscountValue());
        discount.setUnit(req.getDiscountUnit());
        discount.setStartDate(req.getStartDate());
        discount.setEndDate(req.getEndDate());
        discount.setActive(req.getActive() == null || req.getActive());
        discount.setRooms(new HashSet<>(rooms));
    }

    private void validateValueAndDates(ReqDiscountDTO req, List<String> errors) {
        BigDecimal value = req.getDiscountValue();
        if (req.getDiscountUnit() == DiscountUnit.PERCENT
                && (value.compareTo(BigDecimal.ZERO) <= 0 || value.compareTo(BigDecimal.valueOf(100)) >= 0)) {
            errors.add("Discount value must be between 0 and 100");
        }
        if (req.getDiscountUnit() == DiscountUnit.FIXED_AMOUNT && value.compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Discount value must be greater than 0");
        }
        if (req.getStartDate().isAfter(req.getEndDate())) {
            errors.add("Start date must be before or equal to end date");
        }
    }

    // roomIds rỗng = mọi phòng của hotel -> lưu tập rỗng. Có phần tử thì tất cả phải thuộc hotel.
    private Set<Room> resolveRooms(List<Long> roomIds, Long hotelId, List<String> errors) {
        if (roomIds == null || roomIds.isEmpty()) {
            return Set.of();
        }
        Set<Long> wanted = new LinkedHashSet<>(roomIds);
        Map<Long, Room> found = new HashMap<>();
        for (Room room : this.roomRepository.findAllById(wanted)) {
            found.put(room.getId(), room);
        }
        Set<Room> rooms = new HashSet<>();
        for (Long roomId : wanted) {
            Room room = found.get(roomId);
            if (room == null || !room.getHotel().getId().equals(hotelId)) {
                errors.add("Room " + roomId + " does not belong to this hotel");
            } else {
                rooms.add(room);
            }
        }
        return rooms;
    }

    private boolean canManage(Discounts discount, Long callerHotelId) {
        return callerHotelId == SYSTEM_HOTEL_ID || discount.getHotel().getId().equals(callerHotelId);
    }

    private Long callerHotelId() throws Forbidden {
        Hotel hotel = this.userRepository.findById(JwtUtils.getIdUserLogin())
                .map(User::getHotel)
                .orElse(null);
        if (hotel == null) {
            throw new Forbidden("You are not allowed to manage discounts");
        }
        return hotel.getId();
    }
}
