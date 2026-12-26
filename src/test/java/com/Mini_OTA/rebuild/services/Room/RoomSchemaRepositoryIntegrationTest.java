package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.util.constant.MediaKind;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@Tag("mysql")
class RoomSchemaRepositoryIntegrationTest {
    @Autowired private EntityManager em;
    @Autowired private HotelRepository hotelRepository;
    @Autowired private RoomTypeRepository roomTypeRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private AmenityRepository amenityRepository;
    @Autowired private ViewRepository viewRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private PanoramaSceneRepository panoramaSceneRepository;
    @Autowired private com.Mini_OTA.rebuild.service.RoomCalendarService roomCalendarService;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.Mini_OTA.rebuild.search.repository.HotelSearchRepository hotelSearchRepository;
    @org.springframework.test.context.bean.override.mockito.MockitoBean(name = "checkElasticsearch")
    private org.springframework.boot.CommandLineRunner checkElasticsearch;

    private String tag;
    private Hotel hotelA, hotelB;
    private View sea, city, garden;

    @BeforeEach
    void setUp() {
        tag = "RMSR_" + UUID.randomUUID().toString().substring(0, 8);
        hotelA = hotel("A");
        hotelB = hotel("B");
        sea = view("Sea");
        city = view("City");
        garden = view("Garden");
    }

    private Hotel hotel(String label) {
        Hotel h = new Hotel();
        h.setName(tag + "_Hotel_" + label);
        return hotelRepository.save(h);
    }

    private View view(String label) {
        View v = new View();
        v.setName(tag + "_" + label);
        v.setIcon("i");
        return viewRepository.save(v);
    }

    private RoomType type(Hotel hotel, String name, String price) {
        RoomType t = new RoomType();
        t.setName(name);
        t.setPrice(new BigDecimal(price));
        t.setCapacity(2);
        t.setHotel(hotel);
        return roomTypeRepository.saveAndFlush(t);
    }

    private Room room(RoomType type, String number, RoomStatus status, View... views) {
        Room r = new Room();
        r.setRoomNumber(number);
        r.setRoomType(type);
        r.setHotel(type.getHotel());
        r.setStatus(status);
        r.setViews(new HashSet<>(Arrays.asList(views)));
        return roomRepository.saveAndFlush(r);
    }

    private Room room(RoomType type, String number, View... views) {
        return room(type, number, RoomStatus.AVAILABLE, views);
    }

    private Booking booking(Room room, LocalDate in, LocalDate out, PaymentStatus status) {
        Booking b = new Booking();
        b.setCheckIn(in);
        b.setCheckOut(out);
        b.setAmount(new BigDecimal("1000000"));
        b.setBookingDate(LocalDateTime.now());
        b.setExpirationTime(LocalDateTime.now().plusHours(1));
        b.setPaymentStatus(status);
        BookingRoom br = new BookingRoom();
        br.setBooking(b);
        br.setRoom(room);
        br.setPricePerNight(new BigDecimal("1000000"));
        b.setBookingRooms(new ArrayList<>(List.of(br)));
        Booking saved = bookingRepository.save(b);
        em.flush();
        if (status == PaymentStatus.Pending || status == PaymentStatus.PROCESSING || status == PaymentStatus.Completed) {
            roomCalendarService.hold(saved);
        }
        return saved;
    }

    @Test
    void savingRoomType_withoutHotel_fails() {
        RoomType t = new RoomType();
        t.setName(tag + "_NoHotel");
        t.setCapacity(1);
        assertThrows(DataIntegrityViolationException.class, () -> roomTypeRepository.saveAndFlush(t));
    }

    @Test
    void savingRoom_withoutRoomType_fails() {
        Room r = new Room();
        r.setRoomNumber("101");
        r.setHotel(hotelA);
        assertThrows(DataIntegrityViolationException.class, () -> roomRepository.saveAndFlush(r));
    }

    @Test
    void savingRoom_withoutHotel_fails() {
        RoomType t = type(hotelA, tag + "_T", "100");
        Room r = new Room();
        r.setRoomNumber("101");
        r.setRoomType(t);
        assertThrows(DataIntegrityViolationException.class, () -> roomRepository.saveAndFlush(r));
    }

    @Test
    void roomTypeName_uniquePerHotel_sameHotelFails() {
        type(hotelA, tag + "_Deluxe", "100");
        assertThrows(DataIntegrityViolationException.class, () -> type(hotelA, tag + "_Deluxe", "200"));
    }

    @Test
    void roomTypeName_uniquePerHotel_otherHotelOk() {
        type(hotelA, tag + "_Deluxe", "100");
        assertDoesNotThrow(() -> type(hotelB, tag + "_Deluxe", "200"));
    }

    @Test
    void roomNumber_uniquePerHotel_sameHotelFails() {
        RoomType t = type(hotelA, tag + "_T", "100");
        RoomType t2 = type(hotelA, tag + "_T2", "100");
        room(t, "101");
        assertThrows(DataIntegrityViolationException.class, () -> room(t2, "101"));
    }

    @Test
    void roomNumber_uniquePerHotel_otherHotelOk() {
        room(type(hotelA, tag + "_T", "100"), "101");
        assertDoesNotThrow(() -> room(type(hotelB, tag + "_T", "100"), "101"));
    }

    @Test
    void amenity_uniqueNameAndScope() {
        Amenities a = new Amenities();
        a.setName(tag + "_Wifi");
        a.setIcon("i");
        a.setScope(AmenityScope.ROOM);
        amenityRepository.saveAndFlush(a);

        Amenities otherScope = new Amenities();
        otherScope.setName(tag + "_Wifi");
        otherScope.setIcon("i");
        otherScope.setScope(AmenityScope.HOTEL);
        assertDoesNotThrow(() -> amenityRepository.saveAndFlush(otherScope));

        Amenities dup = new Amenities();
        dup.setName(tag + "_Wifi");
        dup.setIcon("i");
        dup.setScope(AmenityScope.ROOM);
        assertThrows(DataIntegrityViolationException.class, () -> amenityRepository.saveAndFlush(dup));
    }

    @Test
    void roomViews_manyToMany_persistAndReload_withoutDuplicates() {
        RoomType t = type(hotelA, tag + "_T", "100");
        Room r = room(t, "101", sea, city);
        r.getViews().add(sea);
        roomRepository.saveAndFlush(r);
        em.clear();

        Room reloaded = roomRepository.fetchViews(List.of(r.getId())).get(0);
        assertEquals(Set.of(sea.getId(), city.getId()),
                reloaded.getViews().stream().map(View::getId).collect(java.util.stream.Collectors.toSet()));
        Number rows = (Number) em.createNativeQuery("SELECT COUNT(*) FROM room_views WHERE room_id = :id")
                .setParameter("id", r.getId()).getSingleResult();
        assertEquals(2, rows.intValue());
    }

    @Test
    void deletingRoomType_doesNotCascadeToRoomsOrBookings() {
        RoomType t = type(hotelA, tag + "_T", "100");
        Room r = room(t, "101");
        booking(r, LocalDate.now().plusDays(3), LocalDate.now().plusDays(4), PaymentStatus.Completed);
        em.clear();

        RoomType managed = roomTypeRepository.findById(t.getId()).orElseThrow();
        assertThrows(DataIntegrityViolationException.class, () -> {
            roomTypeRepository.delete(managed);
            roomTypeRepository.flush();
        });
    }

    @Test
    void roomTypeEntity_hasNoCascadeRemoveOnRooms() throws Exception {
        jakarta.persistence.OneToMany rooms = RoomType.class.getDeclaredField("rooms")
                .getAnnotation(jakarta.persistence.OneToMany.class);
        assertEquals(0, rooms.cascade().length, "RoomType.rooms must not cascade");
        jakarta.persistence.OneToMany bookingRooms = Room.class.getDeclaredField("bookingRooms")
                .getAnnotation(jakarta.persistence.OneToMany.class);
        assertEquals(0, bookingRooms.cascade().length, "Room.bookingRooms must not cascade");
    }

    @Test
    void findByIdAndHotelId_emptyForAnotherHotelsRoomType() {
        RoomType t = type(hotelA, tag + "_T", "100");
        assertTrue(roomTypeRepository.findByIdAndHotelId(t.getId(), hotelA.getId()).isPresent());
        assertTrue(roomTypeRepository.findByIdAndHotelId(t.getId(), hotelB.getId()).isEmpty());
    }

    @Test
    void avgPriceByHotel_averageOfRoomTypePrices_nullWithoutPricedType() {
        assertNull(roomTypeRepository.avgPriceByHotel(hotelA.getId()), "no room type");
        RoomType t1 = type(hotelA, tag + "_T1", "1000000");
        type(hotelA, tag + "_T2", "2500000");
        type(hotelB, tag + "_T3", "9000000");
        RoomType unpriced = type(hotelA, tag + "_T4", "1");
        unpriced.setPrice(null);
        roomTypeRepository.saveAndFlush(unpriced);
        room(t1, "A1");
        room(t1, "A2");
        assertEquals(1750000.0, roomTypeRepository.avgPriceByHotel(hotelA.getId()), 0.001);
    }

    @Test
    void updateRoomTypeByRoomId_changesOnlyScenesOfThatRoom() {
        RoomType t1 = type(hotelA, tag + "_T1", "1000000");
        RoomType t2 = type(hotelA, tag + "_T2", "2500000");
        PanoramaScene ofRoom = scene(room(t1, "A1"));
        PanoramaScene ofOther = scene(room(t1, "A2"));
        PanoramaScene ofHotel = scene(null);
        em.flush();

        panoramaSceneRepository.updateRoomTypeByRoomId(ofRoom.getRoom().getId(), t2);
        em.clear();

        assertEquals(t2.getId(), panoramaSceneRepository.findById(ofRoom.getId()).orElseThrow().getRoomType().getId());
        assertEquals(t1.getId(), panoramaSceneRepository.findById(ofOther.getId()).orElseThrow().getRoomType().getId());
        assertNull(panoramaSceneRepository.findById(ofHotel.getId()).orElseThrow().getRoomType());
    }

    @Test
    void panoramaScenes_onRoomAndRoomType_returnOwnScenesInSortOrder() {
        RoomType t1 = type(hotelA, tag + "_T1", "100");
        RoomType t2 = type(hotelA, tag + "_T2", "100");
        Room r1 = room(t1, "P1");
        Room r2 = room(t1, "P2");
        Room r3 = room(t2, "P3");
        PanoramaScene r1Last = scene(r1, 3);
        PanoramaScene r1First = scene(r1, 1);
        PanoramaScene r2Middle = scene(r2, 2);
        PanoramaScene ofOtherType = scene(r3, 0);
        scene(null, 0);
        em.flush();
        em.clear();

        Room loadedRoom = roomRepository.findById(r1.getId()).orElseThrow();
        RoomType loadedType = roomTypeRepository.findById(t1.getId()).orElseThrow();
        RoomType loadedOtherType = roomTypeRepository.findById(t2.getId()).orElseThrow();

        assertEquals(List.of(r1First.getId(), r1Last.getId()), sceneIds(loadedRoom.getPanoramaScenes()));
        assertEquals(List.of(r1First.getId(), r2Middle.getId(), r1Last.getId()),
                sceneIds(loadedType.getPanoramaScenes()));
        assertEquals(List.of(ofOtherType.getId()), sceneIds(loadedOtherType.getPanoramaScenes()));
    }

    private List<String> sceneIds(List<PanoramaScene> scenes) {
        return scenes.stream().map(PanoramaScene::getId).toList();
    }

    private PanoramaScene scene(Room room, int sortOrder) {
        PanoramaScene scene = scene(room);
        scene.setSortOrder(sortOrder);
        return scene;
    }

    private PanoramaScene scene(Room room) {
        MediaAsset media = new MediaAsset();
        media.setId(UUID.randomUUID().toString());
        media.setOwnerType(room == null ? MediaOwnerType.HOTEL : MediaOwnerType.ROOM);
        media.setOwnerId(room == null ? hotelA.getId() : room.getId());
        media.setKind(MediaKind.PANORAMA);
        media.setObjectKey(tag + "/" + media.getId());
        media.setUrl("https://example.com/" + media.getId());
        em.persist(media);
        PanoramaScene scene = new PanoramaScene();
        scene.setId(UUID.randomUUID().toString());
        scene.setMedia(media);
        scene.setHotel(hotelA);
        scene.setRoom(room);
        scene.setRoomType(room == null ? null : room.getRoomType());
        scene.setNameVi("Panorama");
        em.persist(scene);
        return scene;
    }

    @Test
    void findViewsByRoomType_andByHotel_returnDistinctViews() {
        RoomType t1 = type(hotelA, tag + "_T1", "100");
        RoomType t2 = type(hotelA, tag + "_T2", "100");
        room(t1, "101", sea, city);
        room(t1, "102", sea);
        room(t2, "201", garden, sea);
        room(type(hotelB, tag + "_T", "100"), "101", city);

        assertEquals(List.of(sea.getId(), city.getId()),
                roomRepository.findViewsByRoomType(t1.getId()).stream().map(View::getId).toList());
        assertEquals(List.of(sea.getId(), city.getId(), garden.getId()),
                roomRepository.findViewsByHotel(hotelA.getId()).stream().map(View::getId).toList());
    }

    private List<String> available(RoomType t, Long viewId, LocalDate in, LocalDate out) {
        return roomRepository.findAvailable(t.getId(), viewId, in, out, LocalDateTime.now()).stream().map(Room::getRoomNumber).toList();
    }

    @Test
    void findAvailable_excludesOverlappingNonCancelledBookings_includesCancelled() {
        RoomType t = type(hotelA, tag + "_T", "100");
        Room r1 = room(t, "101");
        Room r2 = room(t, "102");
        Room r3 = room(t, "103");
        Room r4 = room(t, "104");
        Room r5 = room(t, "105");
        LocalDate in = LocalDate.now().plusDays(10);
        LocalDate out = in.plusDays(3);
        booking(r1, in.plusDays(1), in.plusDays(2), PaymentStatus.Completed);
        booking(r2, in.minusDays(2), in.plusDays(1), PaymentStatus.Pending);
        booking(r3, in, out, PaymentStatus.Cancelled);
        booking(r4, in, out, PaymentStatus.REFUNDED);
        booking(r5, in, out, PaymentStatus.REFUND_PENDING);

        assertEquals(List.of("103", "104", "105"), available(t, null, in, out));
    }

    @Test
    void findAvailable_bookingEndingOnCheckIn_orStartingOnCheckOut_doesNotOverlap() {
        RoomType t = type(hotelA, tag + "_T", "100");
        Room r1 = room(t, "101");
        Room r2 = room(t, "102");
        Room r3 = room(t, "103");
        LocalDate in = LocalDate.now().plusDays(10);
        LocalDate out = in.plusDays(2);
        booking(r1, in.minusDays(3), in, PaymentStatus.Completed);
        booking(r2, out, out.plusDays(2), PaymentStatus.Completed);
        booking(r3, in.minusDays(1), out.plusDays(1), PaymentStatus.Completed);

        assertEquals(List.of("101", "102"), available(t, null, in, out));
    }

    @Test
    void findAvailable_excludesMaintenanceRooms_andOtherRoomTypes() {
        RoomType t = type(hotelA, tag + "_T", "100");
        RoomType other = type(hotelA, tag + "_O", "100");
        room(t, "101");
        room(t, "102", RoomStatus.MAINTENANCE);
        room(other, "201");
        LocalDate in = LocalDate.now().plusDays(10);
        assertEquals(List.of("101"), available(t, null, in, in.plusDays(1)));
    }

    @Test
    void findAvailable_viewFilter_matchesAnyOfRoomsViews_nullMeansNoFilter() {
        RoomType t = type(hotelA, tag + "_T", "100");
        room(t, "101", sea, city);
        room(t, "102", city);
        room(t, "103");
        LocalDate in = LocalDate.now().plusDays(10);
        LocalDate out = in.plusDays(1);
        assertEquals(List.of("101"), available(t, sea.getId(), in, out));
        assertEquals(List.of("101", "102"), available(t, city.getId(), in, out));
        assertEquals(List.of(), available(t, garden.getId(), in, out));
        assertEquals(List.of("101", "102", "103"), available(t, null, in, out));
    }

    @Test
    void countAvailableByRoomTypeIds_matchesFindAvailable() {
        RoomType t = type(hotelA, tag + "_T", "100");
        RoomType empty = type(hotelA, tag + "_E", "100");
        Room r1 = room(t, "101");
        room(t, "102");
        room(t, "103", RoomStatus.MAINTENANCE);
        LocalDate in = LocalDate.now().plusDays(10);
        booking(r1, in, in.plusDays(1), PaymentStatus.Completed);

        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : roomRepository.countAvailableByRoomTypeIds(List.of(t.getId(), empty.getId()), in, in.plusDays(1), LocalDateTime.now())) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        assertEquals(1L, counts.get(t.getId()));
        assertNull(counts.get(empty.getId()), "type without free rooms has no row (service maps to 0)");
        assertEquals(available(t, null, in, in.plusDays(1)).size(), counts.get(t.getId()).intValue());
    }

    @Test
    void countUpcomingBookings_countsActiveCalendarNightsFromToday() {
        RoomType t = type(hotelA, tag + "_T", "100");
        Room r = room(t, "101");
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        booking(r, today.minusDays(5), today.minusDays(1), PaymentStatus.Completed);
        booking(r, today.plusDays(2), today.plusDays(3), PaymentStatus.Cancelled);
        booking(r, today.minusDays(1), today, PaymentStatus.Completed);
        assertEquals(0, roomRepository.countUpcomingBookings(r.getId(), today, now));
        booking(r, today, today.plusDays(1), PaymentStatus.Completed);
        assertEquals(1, roomRepository.countUpcomingBookings(r.getId(), today, now));
        assertEquals(4, roomRepository.countAllBookings(r.getId()));
    }
}
