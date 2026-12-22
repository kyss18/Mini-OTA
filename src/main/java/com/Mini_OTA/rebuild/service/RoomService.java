package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqBulkRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomStatusDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUnavailableRangesDTO;
import com.Mini_OTA.rebuild.domain.response.Amenity.ResAmenityDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.domain.response.RoomType.ResRoomTypeDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDetailDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomPaginate;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomUnavailableRange;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResUnavailableRange;
import com.Mini_OTA.rebuild.domain.response.View.ResViewDTO;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.RoomCrud;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class RoomService extends BaseCrudService<Room, Long, ReqRoomDTO, ReqRoomDTO, ResRoomDTO, ResRoomDetailDTO>
        implements RoomCrud {
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final ViewRepository viewRepository;
    private final UserRepository userRepository;
    private final WishlistRepository wishlistRepository;
    private final BookingRepository bookingRepository;
    private final BookingRoomRepository bookingRoomRepository;
    private final MediaService mediaService;
    private final CurrentUserHotel currentUserHotel;
    private final RoomCalendarService roomCalendarService;

    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository,
                       RoomTypeRepository roomTypeRepository, ViewRepository viewRepository,
                       UserRepository userRepository, WishlistRepository wishlistRepository, BookingRepository bookingRepository,
                       BookingRoomRepository bookingRoomRepository, MediaService mediaService,
                       CurrentUserHotel currentUserHotel, RoomCalendarService roomCalendarService) {
        super(roomRepository);
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.viewRepository = viewRepository;
        this.userRepository = userRepository;
        this.wishlistRepository = wishlistRepository;
        this.bookingRepository = bookingRepository;
        this.bookingRoomRepository = bookingRoomRepository;
        this.mediaService = mediaService;
        this.currentUserHotel = currentUserHotel;
        this.roomCalendarService = roomCalendarService;
    }

    // ===================== Manager: /api/manager/rooms (BaseCrudService hooks) =====================
    // POST   /api/manager/rooms       -> create   (inherited)
    // PUT    /api/manager/rooms/{id}  -> update   (OVERRIDDEN: recalc averagePrice only on price change)
    // DELETE /api/manager/rooms/{id}  -> delete(id, cascade) (inherited delete(id) is BLOCKED)
    // GET    /api/v1/rooms/{id}       -> findById (OVERRIDDEN: public detail, not hotel-scoped, 400)

    // Manager lookup, scoped to the caller's hotel: another hotel's room -> 404.
    @Override
    protected Room getEntity(Long id) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        return this.roomRepository.findByIdAndHotelId(id, hotelId)
                .orElseThrow(() -> new NotFound("Room not found"));
    }

    // Hotel from the logged-in manager; roomType must belong to it (404), views must exist
    // (400), room number unique in the hotel (409) — checked in that order while resolving,
    // so every lookup happens once. Invariant: room.hotel = roomType.hotel.
    @Override
    protected Room toEntity(ReqRoomDTO req) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        RoomType roomType = findRoomTypeOfHotel(req.getRoomTypeId(), hotelId);
        Set<View> views = resolveViews(req.getViewIds());
        if (this.roomRepository.existsByHotelIdAndRoomNumber(hotelId, req.getRoomNumber())) {
            throw new Confict("Room number " + req.getRoomNumber() + " already exists in this hotel");
        }
        Room room = new Room();
        room.setRoomNumber(req.getRoomNumber());
        room.setFloor(req.getFloor());
        room.setStatus(req.getStatus() == null ? RoomStatus.AVAILABLE : req.getStatus());
        room.setRoomType(roomType);
        room.setHotel(roomType.getHotel());
        room.setViews(views);
        room.setPrice(req.getPrice());
        applyImages(room, req.getImages());
        return room;
    }

    // Adding a room recalculates the hotel's averagePrice.
    @Override
    protected void afterCreate(Room room) {
        recalculateAveragePrice(room.getHotel().getId());
    }

    // PUT, full replace: new roomType of the same hotel (404), views (400), number unique
    // excluding itself (409). room.hotel never changes; status null = keep.
    @Override
    protected void updateEntity(Room room, ReqRoomDTO req) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        RoomType roomType = findRoomTypeOfHotel(req.getRoomTypeId(), hotelId);
        Set<View> views = resolveViews(req.getViewIds());
        if (this.roomRepository.existsByHotelIdAndRoomNumberAndIdNot(hotelId, req.getRoomNumber(), room.getId())) {
            throw new Confict("Room number " + req.getRoomNumber() + " already exists in this hotel");
        }
        room.setRoomNumber(req.getRoomNumber());
        room.setFloor(req.getFloor());
        if (req.getStatus() != null) {
            room.setStatus(req.getStatus());
        }
        room.setRoomType(roomType);
        room.getViews().clear();
        room.getViews().addAll(views);
        room.setPrice(req.getPrice());
        applyImages(room, req.getImages());
    }

    // OVERRIDES the template: averagePrice is recalculated only when the price really changed
    // (compareTo: 1500000 and 1500000.00 are the same price) — hooks cannot see the old price.
    @Override
    @Transactional
    public ResRoomDTO update(Long id, ReqRoomDTO req) {
        Room room = getEntity(id);
        validateUpdate(room, req);
        BigDecimal oldPrice = room.getPrice();
        updateEntity(room, req);
        boolean priceChanged = oldPrice == null || oldPrice.compareTo(room.getPrice()) != 0;
        Room saved = this.roomRepository.save(room);
        if (priceChanged) {
            recalculateAveragePrice(saved.getHotel().getId());
        }
        return toWriteResponse(saved);
    }

    @Override
    protected ResRoomDTO toWriteResponse(Room room) {
        return toRoomDTO(room);
    }

    // BLOCKED: deleting a room needs the booking / hotspot checks — use delete(id, cascade).
    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("RoomService.delete(id) is not supported; use delete(id, cascade)");
    }

    // BLOCKED: would page over every hotel's rooms — use getMine() / get_rooms_from_hotel().
    @Override
    public Page<ResRoomDetailDTO> findAll(Pageable pageable) {
        throw new UnsupportedOperationException("RoomService.findAll(Pageable) is not supported; use getMine() or get_rooms_from_hotel()");
    }

    private RoomType findRoomTypeOfHotel(Long roomTypeId, Long hotelId) {
        return this.roomTypeRepository.findByIdAndHotelId(roomTypeId, hotelId)
                .orElseThrow(() -> new NotFound("Room type not found"));
    }

    // POST /api/manager/rooms/bulk — all-or-nothing: trùng trong danh sách ->
    // 400, bất kỳ số nào đã có trong hotel -> 409 liệt kê các số đó, không lưu gì.
    @Override
    @Transactional
    public List<ResRoomDTO> createBulk(ReqBulkRoomDTO req) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        RoomType roomType = findRoomTypeOfHotel(req.getRoomTypeId(), hotelId);

        // So trùng không phân biệt hoa thường — khớp collation mặc định của
        // MySQL ở UNIQUE(hotel_id, room_number).
        Set<String> seen = new HashSet<>();
        Set<String> duplicates = new LinkedHashSet<>();
        for (String number : req.getRoomNumbers()) {
            if (!seen.add(number.toUpperCase(Locale.ROOT))) {
                duplicates.add(number);
            }
        }
        if (!duplicates.isEmpty()) {
            throw new ExceptionMessageArrayList(List.of("Duplicate room numbers in request: " + String.join(", ", duplicates)));
        }
        Set<View> views = resolveViews(req.getViewIds());

        List<String> existing = this.roomRepository.findExistingRoomNumbers(hotelId, req.getRoomNumbers());
        if (!existing.isEmpty()) {
            List<String> errors = existing.stream()
                    .map(n -> "Room number " + n + " already exists in this hotel")
                    .toList();
            throw new Confict(new ArrayList<>(errors));
        }

        List<Room> rooms = new ArrayList<>();
        for (String number : req.getRoomNumbers()) {
            Room room = new Room();
            room.setRoomNumber(number);
            room.setFloor(req.getFloor());
            room.setStatus(RoomStatus.AVAILABLE);
            room.setRoomType(roomType);
            room.setHotel(roomType.getHotel());
            room.setViews(new HashSet<>(views));
            room.setPrice(req.getPrice());
            applyImages(room, req.getImages());
            rooms.add(room);
        }
        List<ResRoomDTO> result = new ArrayList<>();
        for (Room saved : this.roomRepository.saveAll(rooms)) {
            result.add(toRoomDTO(saved));
        }
        recalculateAveragePrice(hotelId);
        return result;
    }

    // PATCH /api/manager/rooms/{id}/status
    @Override
    @Transactional
    public ResRoomDTO updateStatus(Long id, ReqRoomStatusDTO req) {
        Room room = getEntity(id);
        room.setStatus(req.getStatus());
        return toRoomDTO(this.roomRepository.save(room));
    }

    // DELETE /api/manager/rooms/{id}
    //  - room still has held nights from today on (active room_calendar rows) -> 409
    //  - còn lịch sử booking (booking_rooms.room_id NOT NULL, không cascade xoá
    //    lịch sử) -> 409, gợi ý chuyển MAINTENANCE thay vì xoá
    //  - cascade = false: panorama của phòng đang được hotspot ngoài phòng trỏ
    //    tới -> 409 kèm danh sách; cascade = true: xoá luôn các hotspot đó.
    // Xoá phòng kéo theo toàn bộ ảnh của phòng (file R2 xoá sau commit) và tour
    // của phòng (khoá ngoại ON DELETE CASCADE). Tính lại averagePrice của hotel.
    @Override
    @Transactional
    public void delete(Long id, boolean cascade) {
        Room room = getEntity(id);
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        if (this.roomRepository.countUpcomingBookings(id, LocalDate.now(), LocalDateTime.now()) > 0) {
            throw new Confict("Room has upcoming bookings and cannot be deleted");
        }
        if (this.roomRepository.countAllBookings(id) > 0) {
            throw new Confict("Room has booking history and cannot be deleted; set its status to MAINTENANCE instead");
        }
        if (!cascade) {
            List<String> blockers = this.mediaService.findOwnerBlockers(MediaOwnerType.ROOM, id);
            if (!blockers.isEmpty()) {
                throw new Confict(blockers);
            }
        }
        this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM, id);
        this.roomRepository.delete(room);
        this.roomRepository.flush();
        recalculateAveragePrice(hotelId);
    }

    // PUT thay toàn bộ ảnh: clear + add lại -> orphanRemoval xoá ảnh cũ.
    private static void applyImages(Room room, List<String> urls) {
        room.getImages().clear();
        if (urls == null) {
            return;
        }
        for (String url : urls) {
            RoomImage image = new RoomImage();
            image.setImage(url);
            image.setRoom(room);
            room.getImages().add(image);
        }
    }

    // GET /api/manager/rooms (?roomTypeId=) — phòng của hotel đang quản lý.
    @Override
    @Transactional
    public List<ResRoomDTO> getMine(Long roomTypeId) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        List<Room> rooms;
        if (roomTypeId != null) {
            findRoomTypeOfHotel(roomTypeId, hotelId);
            rooms = this.roomRepository.findByRoomTypeId(roomTypeId);
        } else {
            rooms = this.roomRepository.findByHotel_Id(hotelId);
        }
        return toRoomDTOs(rooms);
    }

    // GET /api/manager/rooms/{id}
    @Override
    @Transactional
    public ResRoomDTO getMineById(Long id) {
        return toRoomDTO(getEntity(id));
    }

    // GET /api/v1/rooms/me — JWT, không cần permission; 403 nếu user không thuộc hotel nào.
    @Override
    @Transactional
    public List<ResRoomDTO> show_available_room() {
        Long user_id = JwtUtils.getIdUserLogin();
        User caller = this.userRepository.findById(user_id).orElse(null);
        if (caller == null || caller.getHotel() == null) {
            throw new Forbidden("You do not own any hotel");
        }
        return toRoomDTOs(this.roomRepository.findAllRoomByUser(user_id));
    }

    // Id view lạ -> 400 nêu rõ các id không tồn tại.
    private Set<View> resolveViews(List<Long> viewIds) {
        if (viewIds == null || viewIds.isEmpty()) {
            return new HashSet<>();
        }
        List<View> found = this.viewRepository.findAllById(viewIds);
        Set<Long> foundIds = new HashSet<>();
        for (View view : found) {
            foundIds.add(view.getId());
        }
        List<Long> missing = viewIds.stream().filter(id -> !foundIds.contains(id)).toList();
        if (!missing.isEmpty()) {
            throw new ExceptionMessageArrayList(List.of("Views not found: " + missing));
        }
        return new HashSet<>(found);
    }

    // Xoá TOÀN BỘ phòng vật lý của 1 hotel rồi flush — gọi trước khi xoá hotel.
    // Lý do: cascade REMOVE của Hotel chạy theo thứ tự thuộc tính trong metamodel
    // của Hibernate (sắp theo tên: "roomTypes" đứng trước "rooms"), nên nếu để
    // cascade tự làm, RoomType bị xoá trước; khi tới Room, Hibernate gán
    // room.room_type_id = NULL (tham chiếu tới entity đã xoá) -> vi phạm NOT NULL
    // -> 500. Xoá phòng trước (kéo theo wishlist/review/room_views) thì loại
    // phòng xoá sau không còn ai tham chiếu. Caller tự chặn hotel còn booking.
    public void deleteRoomsOfHotel(Long hotelId) {
        List<Room> rooms = this.roomRepository.findByHotel_Id(hotelId);
        if (!rooms.isEmpty()) {
            this.roomRepository.deleteAll(rooms);
        }
        this.roomRepository.flush();
    }

    // ===================== averagePrice =====================

    // Hotel.averagePrice = AVG(Room.price) của mọi phòng thuộc hotel — tự tính
    // lại (KHÔNG cho sửa tay) khi 1 phòng được tạo / đổi giá / xoá. Luôn tính
    // lại từ đầu bằng AVG() thay vì cộng/trừ dần. null nếu hotel chưa có phòng
    // — FE tự ẩn badge giá.
    public void recalculateAveragePrice(Long hotelId) {
        Double avg = this.roomRepository.avgPriceByHotel(hotelId);
        this.hotelRepository.findById(hotelId).ifPresent(hotel -> {
            hotel.setAveragePrice(avg == null ? null : BigDecimal.valueOf(avg));
            this.hotelRepository.save(hotel);
        });
    }

    // Backfill (idempotent) cho toàn bộ hotel — gọi từ StartupRunner lúc khởi động.
    public void recalculateAllHotelAveragePrices() {
        this.hotelRepository.findAll().forEach(hotel -> recalculateAveragePrice(hotel.getId()));
    }

    // ===================== Public =====================

    // GET /api/v1/rooms/{id} — công khai. Giá/ảnh là của phòng; tiện nghi nằm trong roomType.
    // OVERRIDES the template: the public read is not hotel-scoped (findDetail, not getEntity)
    // and a missing room is 400 "This room is not exist".
    @Override
    @Transactional
    public ResRoomDetailDTO findById(Long id) {
        Room room = this.roomRepository.findDetail(id)
                .orElseThrow(() -> new ExceptMessage("This room is not exist"));
        validateRead(room);
        return toReadResponse(room);
    }

    // Public detail: wishlisted (only with a token), discount tags, unavailable ranges.
    @Override
    protected ResRoomDetailDTO toReadResponse(Room room) {
        Long id = room.getId();
        // Endpoint công khai nên request có thể không có token. Chỉ tra
        // wishlist khi thực sự có user đăng nhập: getCurrentUserLogin() null-safe,
        // getIdUserLogin() thì không.
        boolean wishlisted = false;
        if (JwtUtils.getCurrentUserLogin().isPresent()) {
            Long userId = JwtUtils.getIdUserLogin();
            wishlisted = this.wishlistRepository.existsByRoomAndUser(id, userId);
        }

        Map<Long, ResRoomTypeDTO> typeDtos = toRoomTypeDTOMap(List.of(room.getRoomType()));
        ResRoomDetailDTO dto = toRoomDetailDTO(room, typeDtos);
        dto.setDiscounts(findDiscountTags(List.of(room.getId())).getOrDefault(room.getId(), new ArrayList<>()));
        dto.setWishlisted(wishlisted);

        // Same date window as POST /rooms/unavailable-ranges. One room_calendar
        // query over [minDate, maxDate), so ranges are already inside the window.
        BookingWindow window = BookingWindow.current();
        List<RoomCalendar> nights = this.roomCalendarService.findActive(
                List.of(id), window.minDate(), window.maxDate(), LocalDateTime.now());
        dto.setMinDate(window.minDate());
        dto.setMaxDate(window.maxDate());
        dto.setUnavailableRanges(mergeRanges(nights).getOrDefault(id, new ArrayList<>()));
        return dto;
    }

    // GET /api/v1/hotel/{id_hotel}/rooms — công khai, có phân trang. Hotel không
    // tồn tại -> 404. Mỗi phòng gắn cờ wishlisted (false nếu không có token).
    @Override
    @Transactional
    public ResRoomPaginate get_rooms_from_hotel(Long idHotel, Pageable pageable) {
        if (!this.hotelRepository.existsById(idHotel)) {
            throw new NotFound("Hotel not found");
        }

        Set<Long> wishRoomIds = Collections.emptySet();
        if (JwtUtils.getCurrentUserLogin().isPresent()) {
            Long userId = JwtUtils.getIdUserLogin();
            wishRoomIds = new HashSet<>(this.wishlistRepository.findRoomIdsByUserId(userId));
        }

        int current = pageable.getPageNumber() + 1;
        int pageSize = pageable.getPageSize();
        Page<Room> page = this.roomRepository.findRoomsByHotelId(idHotel, mapRoomSort(pageable));
        List<Room> rooms = page.getContent();

        // Đổ sẵn roomType/views + DTO loại phòng + tag khuyến mãi cho cả trang
        // bằng số query cố định (không phụ thuộc số phòng) -> hết N+1.
        Map<Long, List<ResDiscountTagDTO>> tagsByRoom = Collections.emptyMap();
        Map<Long, ResRoomTypeDTO> typeDtos = Collections.emptyMap();
        if (!rooms.isEmpty()) {
            List<Long> ids = rooms.stream().map(Room::getId).toList();
            this.roomRepository.fetchRoomType(ids);
            this.roomRepository.fetchViews(ids);
            this.roomRepository.fetchImages(ids);
            typeDtos = toRoomTypeDTOMap(rooms.stream().map(Room::getRoomType).toList());
            tagsByRoom = findDiscountTags(ids);
        }

        Meta meta = new Meta();
        meta.setCurrent(current);
        meta.setPageSize(pageSize);
        meta.setTotal(page.getTotalElements());
        meta.setTotalPages(page.getTotalPages());

        List<ResRoomDetailDTO> result = new ArrayList<>();
        for (Room room : rooms) {
            ResRoomDetailDTO dto = toRoomDetailDTO(room, typeDtos);
            dto.setDiscounts(tagsByRoom.getOrDefault(room.getId(), new ArrayList<>()));
            dto.setWishlisted(wishRoomIds.contains(room.getId()));
            result.add(dto);
        }

        ResRoomPaginate res = new ResRoomPaginate();
        res.setMeta(meta);
        res.setResult(result);
        return res;
    }

    // ?sort= của GET /api/v1/hotel/{id}/rooms. Room không còn name/capacity
    // (đã chuyển sang RoomType) -> map tên cũ sang thuộc tính mới để
    // FE cũ vẫn chạy; thuộc tính lạ -> 400 thay vì PropertyReferenceException (500).
    private static final Map<String, String> ROOM_SORT_PROPERTIES = Map.ofEntries(
            Map.entry("id", "id"),
            Map.entry("roomNumber", "roomNumber"),
            Map.entry("name", "roomNumber"),
            Map.entry("floor", "floor"),
            Map.entry("status", "status"),
            Map.entry("createdAt", "createdAt"),
            Map.entry("updatedAt", "updatedAt"),
            Map.entry("price", "price"),
            Map.entry("capacity", "roomType.capacity"),
            Map.entry("roomType.capacity", "roomType.capacity"),
            Map.entry("roomType.name", "roomType.name"));

    static Pageable mapRoomSort(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged() || pageable.getSort().isUnsorted()) {
            return pageable;
        }
        List<Sort.Order> orders = new ArrayList<>();
        List<String> invalid = new ArrayList<>();
        for (Sort.Order order : pageable.getSort()) {
            String mapped = ROOM_SORT_PROPERTIES.get(order.getProperty());
            if (mapped == null) {
                invalid.add(order.getProperty());
            } else {
                orders.add(order.withProperty(mapped));
            }
        }
        if (!invalid.isEmpty()) {
            throw new ExceptionMessageArrayList(List.of("Unsupported sort property: " + String.join(", ", invalid)
                    + ". Allowed: " + String.join(", ", new TreeSet<>(ROOM_SORT_PROPERTIES.keySet()))));
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
    }

    // POST /api/v1/rooms/unavailable-ranges — công khai, không cần token.
    // Exactly 2 queries: one checks every roomId exists, one reads the held nights
    // (room_calendar) of those rooms inside the window shared with GET /rooms/{id}.
    @Override
    public List<ResRoomUnavailableRange> get_unavailable_ranges(ReqUnavailableRangesDTO reqUnavailableRangesDTO) throws NotFound {
        List<Long> roomIds = new ArrayList<>(new HashSet<>(reqUnavailableRangesDTO.getRoomIds()));

        List<Room> foundRooms = this.roomRepository.findAllById(roomIds);
        Set<Long> foundIds = new HashSet<>();
        for (Room room : foundRooms) {
            foundIds.add(room.getId());
        }
        List<String> error = new ArrayList<>();
        for (Long roomId : roomIds) {
            if (!foundIds.contains(roomId)) {
                error.add("Room not found: " + roomId);
            }
        }
        if (!error.isEmpty()) {
            throw new NotFound(error);
        }

        BookingWindow window = BookingWindow.current();
        Map<Long, List<ResUnavailableRange>> rangesByRoom = mergeRanges(this.roomCalendarService.findActive(
                roomIds, window.minDate(), window.maxDate(), LocalDateTime.now()));

        List<ResRoomUnavailableRange> result = new ArrayList<>();
        for (Long roomId : roomIds) {
            result.add(new ResRoomUnavailableRange(roomId, rangesByRoom.getOrDefault(roomId, Collections.emptyList())));
        }
        return result;
    }

    // Booking window, recomputed per request: minDate = date part of now + 36h,
    // maxDate = today + 2 months.
    record BookingWindow(LocalDate minDate, LocalDate maxDate) {
        static BookingWindow current() {
            return new BookingWindow(LocalDateTime.now().plusHours(36).toLocalDate(), LocalDate.now().plusMonths(2));
        }
    }

    // Merge consecutive nights of each room into {first night, last night + 1}.
    // Input is re-sorted by (roomId, nightDate): 8->10 and 10->12 become [{08, 12}].
    static Map<Long, List<ResUnavailableRange>> mergeRanges(List<RoomCalendar> calendarRows) {
        List<RoomCalendar> nights = new ArrayList<>(calendarRows);
        nights.sort(Comparator.comparing((RoomCalendar rc) -> rc.getId().getRoomId())
                .thenComparing(rc -> rc.getId().getNightDate()));
        Map<Long, List<ResUnavailableRange>> rangesByRoom = new HashMap<>();
        Long currentRoom = null;
        LocalDate start = null;
        LocalDate end = null;
        for (RoomCalendar night : nights) {
            Long roomId = night.getId().getRoomId();
            LocalDate date = night.getId().getNightDate();
            if (roomId.equals(currentRoom) && date.equals(end)) {
                end = date.plusDays(1);
                continue;
            }
            if (currentRoom != null) {
                rangesByRoom.computeIfAbsent(currentRoom, k -> new ArrayList<>()).add(new ResUnavailableRange(start, end));
            }
            currentRoom = roomId;
            start = date;
            end = date.plusDays(1);
        }
        if (currentRoom != null) {
            rangesByRoom.computeIfAbsent(currentRoom, k -> new ArrayList<>()).add(new ResUnavailableRange(start, end));
        }
        return rangesByRoom;
    }

    // ===================== Discount tags =====================

    // Tag khuyến mãi cho khách (docs/modules/Discount/DISCOUNT_API.md mục 4):
    // chỉ discount active, endDate >= hôm nay (giờ VN), áp cho phòng (kể cả
    // discount roomIds = [] của hotel). 1 query cho cả lô phòng. Phòng không có
    // tag thì không có key trong map (caller tự lấy []).
    public Map<Long, List<ResDiscountTagDTO>> findDiscountTags(Collection<Long> roomIds) {
        if (roomIds == null || roomIds.isEmpty()) {
            return new HashMap<>();
        }
        return ResDiscountTagDTO.groupByRoom(
                this.roomRepository.findDiscountTagsByRoomIds(roomIds, DiscountPricing.today()));
    }

    // Tag gom theo loại phòng: hợp (không trùng discount) các tag của mọi phòng
    // thuộc loại đó. Discount vẫn gắn theo Room (discount_rooms).
    // TODO: chuyển Discount sang gắn theo RoomType.
    public Map<Long, List<ResDiscountTagDTO>> findDiscountTagsByRoomTypes(Collection<Long> roomTypeIds) {
        Map<Long, LinkedHashMap<Long, ResDiscountTagDTO>> unique = new HashMap<>();
        if (roomTypeIds == null || roomTypeIds.isEmpty()) {
            return new HashMap<>();
        }
        for (Object[] row : this.roomRepository.findDiscountTagsByRoomTypeIds(roomTypeIds, DiscountPricing.today())) {
            Long roomTypeId = (Long) row[0];
            Discounts discount = (Discounts) row[1];
            unique.computeIfAbsent(roomTypeId, k -> new LinkedHashMap<>())
                    .putIfAbsent(discount.getId(), ResDiscountTagDTO.from(discount));
        }
        Map<Long, List<ResDiscountTagDTO>> result = new HashMap<>();
        unique.forEach((k, v) -> result.put(k, new ArrayList<>(v.values())));
        return result;
    }

    // Đổ tag vào field @Transient Room.discounts cho các API còn trả thẳng
    // entity Room (wishlist).
    public void attachDiscountTags(Collection<Room> rooms) {
        if (rooms == null || rooms.isEmpty()) {
            return;
        }
        List<Long> ids = rooms.stream().map(Room::getId).toList();
        Map<Long, List<ResDiscountTagDTO>> tagsByRoom = findDiscountTags(ids);
        for (Room room : rooms) {
            room.setDiscounts(tagsByRoom.getOrDefault(room.getId(), new ArrayList<>()));
        }
    }

    // ===================== Mapping =====================

    // Room -> ResRoomDTO. Chạm roomType/views (LAZY) nên phải gọi trong transaction.
    public ResRoomDTO toRoomDTO(Room room) {
        ResRoomDTO dto = new ResRoomDTO();
        dto.setId(room.getId());
        dto.setRoomNumber(room.getRoomNumber());
        dto.setFloor(room.getFloor());
        dto.setStatus(room.getStatus());
        dto.setPrice(room.getPrice());
        dto.setImages(toImageUrls(room));
        if (room.getRoomType() != null) {
            dto.setRoomType(new ResRoomDTO.RoomTypeRef(room.getRoomType().getId(), room.getRoomType().getName()));
        }
        dto.setViews(toViewDTOs(room.getViews()));
        return dto;
    }

    // Bản theo lô: đổ sẵn roomType + views (2 query) rồi map, không N+1.
    public List<ResRoomDTO> toRoomDTOs(List<Room> rooms) {
        if (rooms == null || rooms.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = rooms.stream().map(Room::getId).toList();
        this.roomRepository.fetchRoomType(ids);
        this.roomRepository.fetchViews(ids);
        this.roomRepository.fetchImages(ids);
        List<ResRoomDTO> result = new ArrayList<>();
        for (Room room : rooms) {
            result.add(toRoomDTO(room));
        }
        return result;
    }

    // Như toRoomDTOs nhưng kèm tag khuyến mãi ([] nếu không có) — cho danh sách
    // phòng công khai trong hotel (DISCOUNT_API.md mục 4: mọi Room trả cho khách
    // đều có discounts). 1 query tag cho cả lô.
    public List<ResRoomDTO> toPublicRoomDTOs(List<Room> rooms) {
        List<ResRoomDTO> result = toRoomDTOs(rooms);
        if (result.isEmpty()) {
            return result;
        }
        Map<Long, List<ResDiscountTagDTO>> tags = findDiscountTags(rooms.stream().map(Room::getId).toList());
        for (ResRoomDTO dto : result) {
            dto.setDiscounts(tags.getOrDefault(dto.getId(), new ArrayList<>()));
        }
        return result;
    }

    private ResRoomDetailDTO toRoomDetailDTO(Room room, Map<Long, ResRoomTypeDTO> typeDtos) {
        ResRoomDetailDTO dto = new ResRoomDetailDTO();
        dto.setId(room.getId());
        dto.setRoomNumber(room.getRoomNumber());
        dto.setFloor(room.getFloor());
        dto.setStatus(room.getStatus());
        dto.setPrice(room.getPrice());
        dto.setImages(toImageUrls(room));
        dto.setRoomType(room.getRoomType() == null ? null : typeDtos.get(room.getRoomType().getId()));
        dto.setViews(toViewDTOs(room.getViews()));
        dto.setCreatedAt(room.getCreatedAt());
        dto.setUpdatedAt(room.getUpdatedAt());
        dto.setCreatedBy(room.getCreatedBy());
        dto.setUpdatedBy(room.getUpdatedBy());
        return dto;
    }

    private static List<String> toImageUrls(Room room) {
        if (room.getImages() == null) {
            return new ArrayList<>();
        }
        return room.getImages().stream().map(RoomImage::getImage).toList();
    }

    private static List<ResViewDTO> toViewDTOs(Collection<View> views) {
        if (views == null) {
            return new ArrayList<>();
        }
        return views.stream()
                .sorted(Comparator.comparing(View::getId))
                .map(ResViewDTO::from)
                .toList();
    }

    // RoomType -> ResRoomTypeDTO theo lô, số query cố định (không phụ thuộc số
    // loại phòng): amenities, giá thấp nhất, tổng phòng, view gộp, tag khuyến mãi, và
    // số phòng trống khi có checkIn/checkOut (null = không tính, availableRooms = null).
    // Gọi trong transaction (các collection LAZY được init trên instance đang managed).
    public List<ResRoomTypeDTO> toRoomTypeDTOs(List<RoomType> types, LocalDate checkIn, LocalDate checkOut) {
        List<ResRoomTypeDTO> result = new ArrayList<>();
        if (types == null || types.isEmpty()) {
            return result;
        }
        List<Long> ids = types.stream().map(RoomType::getId).distinct().toList();
        this.roomTypeRepository.fetchAmenities(ids);
        Map<Long, BigDecimal> minPrices = new HashMap<>();
        for (Object[] row : this.roomRepository.minPriceByRoomTypeIds(ids)) {
            minPrices.put((Long) row[0], (BigDecimal) row[1]);
        }
        Map<Long, Long> totals = toCountMap(this.roomRepository.countByRoomTypeIds(ids));
        Map<Long, Long> available = checkIn != null && checkOut != null
                ? toCountMap(this.roomRepository.countAvailableByRoomTypeIds(ids, checkIn, checkOut, LocalDateTime.now()))
                : null;
        Map<Long, LinkedHashMap<Long, View>> viewsByType = new HashMap<>();
        for (Object[] row : this.roomRepository.findViewsByRoomTypeIds(ids)) {
            View view = (View) row[1];
            viewsByType.computeIfAbsent((Long) row[0], k -> new LinkedHashMap<>()).putIfAbsent(view.getId(), view);
        }
        Map<Long, List<ResDiscountTagDTO>> tags = findDiscountTagsByRoomTypes(ids);

        Set<Long> done = new HashSet<>();
        for (RoomType type : types) {
            if (!done.add(type.getId())) {
                continue;
            }
            ResRoomTypeDTO dto = new ResRoomTypeDTO();
            dto.setId(type.getId());
            dto.setName(type.getName());
            dto.setMinPrice(minPrices.get(type.getId()));
            dto.setCapacity(type.getCapacity());
            dto.setAllowSmoking(type.getAllowSmoking());
            dto.setAllowPets(type.getAllowPets());
            dto.setCancellationPolicy(type.getCancellationPolicy());
            dto.setDescription(type.getDescription());
            dto.setThumbnail(type.getThumbnail());
            dto.setAmenities(type.getAmenities() == null ? new ArrayList<>()
                    : type.getAmenities().stream()
                    .sorted(Comparator.comparing(Amenities::getId))
                    .map(ResAmenityDTO::from)
                    .toList());
            LinkedHashMap<Long, View> views = viewsByType.get(type.getId());
            dto.setViews(views == null ? new ArrayList<>() : views.values().stream().map(ResViewDTO::from).toList());
            dto.setTotalRooms(totals.getOrDefault(type.getId(), 0L));
            dto.setAvailableRooms(available == null ? null : available.getOrDefault(type.getId(), 0L));
            dto.setDiscounts(tags.getOrDefault(type.getId(), new ArrayList<>()));
            result.add(dto);
        }
        return result;
    }

    private Map<Long, ResRoomTypeDTO> toRoomTypeDTOMap(List<RoomType> types) {
        Map<Long, ResRoomTypeDTO> map = new HashMap<>();
        List<RoomType> nonNull = types.stream().filter(Objects::nonNull).toList();
        for (ResRoomTypeDTO dto : toRoomTypeDTOs(nonNull, null, null)) {
            map.put(dto.getId(), dto);
        }
        return map;
    }

    // Mỗi dòng {Long id, Long count} -> Map id -> count.
    private static Map<Long, Long> toCountMap(List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }
}
