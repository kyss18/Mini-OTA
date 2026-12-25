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
    private final PanoramaSceneRepository panoramaSceneRepository;

    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository,
                       RoomTypeRepository roomTypeRepository, ViewRepository viewRepository,
                       UserRepository userRepository, WishlistRepository wishlistRepository, BookingRepository bookingRepository,
                       BookingRoomRepository bookingRoomRepository, MediaService mediaService,
                       CurrentUserHotel currentUserHotel, RoomCalendarService roomCalendarService,
                       PanoramaSceneRepository panoramaSceneRepository) {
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
        this.panoramaSceneRepository = panoramaSceneRepository;
    }

    @Override
    protected Room getEntity(Long id) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        return this.roomRepository.findByIdAndHotelId(id, hotelId)
                .orElseThrow(() -> new NotFound("Room not found"));
    }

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
        return room;
    }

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
        if (!roomType.getId().equals(room.getRoomType().getId())) {
            this.panoramaSceneRepository.updateRoomTypeByRoomId(room.getId(), roomType);
        }
        room.setRoomType(roomType);
        room.getViews().clear();
        room.getViews().addAll(views);
    }

    @Override
    protected ResRoomDTO toWriteResponse(Room room) {
        return toRoomDTO(room);
    }

    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("RoomService.delete(id) is not supported; use delete(id, cascade)");
    }

    @Override
    public Page<ResRoomDetailDTO> findAll(Pageable pageable) {
        throw new UnsupportedOperationException("RoomService.findAll(Pageable) is not supported; use getMine() or get_rooms_from_hotel()");
    }

    private RoomType findRoomTypeOfHotel(Long roomTypeId, Long hotelId) {
        return this.roomTypeRepository.findByIdAndHotelId(roomTypeId, hotelId)
                .orElseThrow(() -> new NotFound("Room type not found"));
    }

    @Override
    @Transactional
    public List<ResRoomDTO> createBulk(ReqBulkRoomDTO req) {
        Long hotelId = this.currentUserHotel.currentUserHotelId();
        RoomType roomType = findRoomTypeOfHotel(req.getRoomTypeId(), hotelId);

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
            rooms.add(room);
        }
        List<ResRoomDTO> result = new ArrayList<>();
        for (Room saved : this.roomRepository.saveAll(rooms)) {
            result.add(toRoomDTO(saved));
        }
        return result;
    }

    @Override
    @Transactional
    public ResRoomDTO updateStatus(Long id, ReqRoomStatusDTO req) {
        Room room = getEntity(id);
        room.setStatus(req.getStatus());
        return toRoomDTO(this.roomRepository.save(room));
    }

    @Override
    @Transactional
    public void delete(Long id, boolean cascade) {
        Room room = getEntity(id);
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
    }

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

    @Override
    @Transactional
    public ResRoomDTO getMineById(Long id) {
        return toRoomDTO(getEntity(id));
    }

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

    public void deleteRoomsOfHotel(Long hotelId) {
        List<Room> rooms = this.roomRepository.findByHotel_Id(hotelId);
        if (!rooms.isEmpty()) {
            this.roomRepository.deleteAll(rooms);
        }
        this.roomRepository.flush();
    }

    public void recalculateAveragePrice(Long hotelId) {
        Double avg = this.roomTypeRepository.avgPriceByHotel(hotelId);
        this.hotelRepository.findById(hotelId).ifPresent(hotel -> {
            hotel.setAveragePrice(avg == null ? null : BigDecimal.valueOf(avg));
            this.hotelRepository.save(hotel);
        });
    }

    public void recalculateAllHotelAveragePrices() {
        this.hotelRepository.findAll().forEach(hotel -> recalculateAveragePrice(hotel.getId()));
    }

    @Override
    @Transactional
    public ResRoomDetailDTO findById(Long id) {
        Room room = this.roomRepository.findDetail(id)
                .orElseThrow(() -> new ExceptMessage("This room is not exist"));
        validateRead(room);
        return toReadResponse(room);
    }

    @Override
    protected ResRoomDetailDTO toReadResponse(Room room) {
        Long id = room.getId();
        boolean wishlisted = false;
        if (JwtUtils.getCurrentUserLogin().isPresent()) {
            Long userId = JwtUtils.getIdUserLogin();
            wishlisted = this.wishlistRepository.existsByRoomAndUser(id, userId);
        }

        Map<Long, ResRoomTypeDTO> typeDtos = toRoomTypeDTOMap(List.of(room.getRoomType()));
        ResRoomDetailDTO dto = toRoomDetailDTO(room, typeDtos);
        dto.setDiscounts(findDiscountTags(List.of(room.getId())).getOrDefault(room.getId(), new ArrayList<>()));
        dto.setWishlisted(wishlisted);

        BookingWindow window = BookingWindow.current();
        List<RoomCalendar> nights = this.roomCalendarService.findActive(
                List.of(id), window.minDate(), window.maxDate(), LocalDateTime.now());
        dto.setMinDate(window.minDate());
        dto.setMaxDate(window.maxDate());
        dto.setUnavailableRanges(mergeRanges(nights).getOrDefault(id, new ArrayList<>()));
        return dto;
    }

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

        Map<Long, List<ResDiscountTagDTO>> tagsByRoom = Collections.emptyMap();
        Map<Long, ResRoomTypeDTO> typeDtos = Collections.emptyMap();
        if (!rooms.isEmpty()) {
            List<Long> ids = rooms.stream().map(Room::getId).toList();
            this.roomRepository.fetchRoomType(ids);
            this.roomRepository.fetchViews(ids);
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

    private static final Map<String, String> ROOM_SORT_PROPERTIES = Map.ofEntries(
            Map.entry("id", "id"),
            Map.entry("roomNumber", "roomNumber"),
            Map.entry("name", "roomNumber"),
            Map.entry("floor", "floor"),
            Map.entry("status", "status"),
            Map.entry("createdAt", "createdAt"),
            Map.entry("updatedAt", "updatedAt"),
            Map.entry("price", "roomType.price"),
            Map.entry("roomType.price", "roomType.price"),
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

    record BookingWindow(LocalDate minDate, LocalDate maxDate) {
        static BookingWindow current() {
            return new BookingWindow(LocalDateTime.now().plusHours(36).toLocalDate(), LocalDate.now().plusMonths(2));
        }
    }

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

    public Map<Long, List<ResDiscountTagDTO>> findDiscountTags(Collection<Long> roomIds) {
        if (roomIds == null || roomIds.isEmpty()) {
            return new HashMap<>();
        }
        return ResDiscountTagDTO.groupByRoom(
                this.roomRepository.findDiscountTagsByRoomIds(roomIds, DiscountPricing.today()));
    }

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

    public ResRoomDTO toRoomDTO(Room room) {
        ResRoomDTO dto = new ResRoomDTO();
        dto.setId(room.getId());
        dto.setRoomNumber(room.getRoomNumber());
        dto.setFloor(room.getFloor());
        dto.setStatus(room.getStatus());
        if (room.getRoomType() != null) {
            dto.setRoomType(new ResRoomDTO.RoomTypeRef(room.getRoomType().getId(), room.getRoomType().getName(),
                    room.getRoomType().getPrice()));
        }
        dto.setViews(toViewDTOs(room.getViews()));
        return dto;
    }

    public List<ResRoomDTO> toRoomDTOs(List<Room> rooms) {
        if (rooms == null || rooms.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = rooms.stream().map(Room::getId).toList();
        this.roomRepository.fetchRoomType(ids);
        this.roomRepository.fetchViews(ids);
        List<ResRoomDTO> result = new ArrayList<>();
        for (Room room : rooms) {
            result.add(toRoomDTO(room));
        }
        return result;
    }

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
        dto.setRoomType(room.getRoomType() == null ? null : typeDtos.get(room.getRoomType().getId()));
        dto.setViews(toViewDTOs(room.getViews()));
        dto.setCreatedAt(room.getCreatedAt());
        dto.setUpdatedAt(room.getUpdatedAt());
        dto.setCreatedBy(room.getCreatedBy());
        dto.setUpdatedBy(room.getUpdatedBy());
        return dto;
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

    public List<ResRoomTypeDTO> toRoomTypeDTOs(List<RoomType> types, LocalDate checkIn, LocalDate checkOut) {
        List<ResRoomTypeDTO> result = new ArrayList<>();
        if (types == null || types.isEmpty()) {
            return result;
        }
        List<Long> ids = types.stream().map(RoomType::getId).distinct().toList();
        this.roomTypeRepository.fetchAmenities(ids);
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
            dto.setPrice(type.getPrice());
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

    private static Map<Long, Long> toCountMap(List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }
}
