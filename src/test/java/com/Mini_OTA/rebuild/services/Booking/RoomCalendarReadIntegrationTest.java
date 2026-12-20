package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// docs/modules/Booking/RoomCalendarTest.md — F (READ), real MySQL.
// GET /api/v1/rooms/{id} and POST /api/v1/rooms/unavailable-ranges through MockMvc
// (public, no JWT); RoomRepository availability queries called directly.
class RoomCalendarReadIntegrationTest extends RoomCalendarFixture {

    @Autowired
    private RoomService roomService;
    @Autowired
    private UserRepository userRepository;

    // The window RoomService computes for this run.
    private final LocalDate minDate = LocalDateTime.now().plusHours(36).toLocalDate();
    private final LocalDate maxDate = LocalDate.now().plusMonths(2);

    private static List<String> ranges(JsonNode array) {
        List<String> out = new ArrayList<>();
        for (JsonNode r : array) {
            out.add(r.get("startDate").asText() + ".." + r.get("endDate").asText());
        }
        return out;
    }

    private static String r(LocalDate start, LocalDate end) {
        return start + ".." + end;
    }

    private List<String> getRanges(Room room) throws Exception {
        Resp resp = getRoom(room.getId());
        assertEquals(200, resp.status(), resp.toString());
        return ranges(resp.data().get("unavailableRanges"));
    }

    private Map<Long, List<String>> postRanges(Room... rooms) throws Exception {
        List<Long> ids = new ArrayList<>();
        for (Room room : rooms) {
            ids.add(room.getId());
        }
        Resp resp = postUnavailableRanges(ids);
        assertEquals(200, resp.status(), resp.toString());
        Map<Long, List<String>> out = new HashMap<>();
        for (JsonNode item : resp.data()) {
            out.put(item.get("roomId").asLong(), ranges(item.get("unavailableRanges")));
        }
        return out;
    }

    @Test
    @DisplayName("READ-01 GET /rooms/{id}, booking 8->10 -> [{8,10}]")
    void read01_singleRange() throws Exception {
        book(minDate.plusDays(8), minDate.plusDays(10), a);

        assertEquals(List.of(r(minDate.plusDays(8), minDate.plusDays(10))), getRanges(a));
    }

    @Test
    @DisplayName("READ-02 8->10 and 10->12 -> [{8,12}]")
    void read02_adjacentBookingsMerge() throws Exception {
        book(minDate.plusDays(8), minDate.plusDays(10), a);
        book(minDate.plusDays(10), minDate.plusDays(12), a);

        assertEquals(List.of(r(minDate.plusDays(8), minDate.plusDays(12))), getRanges(a));
        assertEquals(List.of(r(minDate.plusDays(8), minDate.plusDays(12))), postRanges(a).get(a.getId()));
    }

    @Test
    @DisplayName("READ-03 booking starting before minDate -> startDate = minDate")
    void read03_clampedToMinDate() throws Exception {
        book(LocalDate.now(), minDate.plusDays(2), a);

        assertEquals(List.of(r(minDate, minDate.plusDays(2))), getRanges(a));
        assertEquals(List.of(r(minDate, minDate.plusDays(2))), postRanges(a).get(a.getId()));
    }

    @Test
    @DisplayName("READ-04 booking past maxDate -> endDate = maxDate")
    void read04_clampedToMaxDate() throws Exception {
        book(maxDate.minusDays(2), maxDate.plusDays(2), a);

        assertEquals(List.of(r(maxDate.minusDays(2), maxDate)), getRanges(a));
        assertEquals(List.of(r(maxDate.minusDays(2), maxDate)), postRanges(a).get(a.getId()));
    }

    @Test
    @DisplayName("READ-05 expired Pending (rows still there, expires_at passed) -> not shown")
    void read05_expiredPendingHidden() throws Exception {
        Long id = book(minDate.plusDays(3), minDate.plusDays(5), a);
        expire(id);
        assertEquals(2, calOfBooking(id).size(), "rows are still in the table");

        assertTrue(getRanges(a).isEmpty());
        assertTrue(postRanges(a).get(a.getId()).isEmpty());
    }

    @Test
    @DisplayName("READ-06 POST [a,b], b free -> b -> []")
    void read06_freeRoomEmptyList() throws Exception {
        book(minDate.plusDays(3), minDate.plusDays(5), a);

        Map<Long, List<String>> result = postRanges(a, b);

        assertEquals(2, result.size());
        assertEquals(List.of(r(minDate.plusDays(3), minDate.plusDays(5))), result.get(a.getId()));
        assertEquals(List.of(), result.get(b.getId()));
    }

    @Test
    @DisplayName("READ-07 POST with a room that does not exist -> 404")
    void read07_unknownRoom404() throws Exception {
        Resp resp = postUnavailableRanges(List.of(a.getId(), 987654321L));

        assertEquals(404, resp.status(), resp.toString());
    }

    @Test
    @DisplayName("READ-08 GET vs POST for the same room -> same ranges")
    void read08_getEqualsPost() throws Exception {
        book(LocalDate.now(), minDate.plusDays(1), a);
        book(minDate.plusDays(4), minDate.plusDays(6), a);
        book(minDate.plusDays(6), minDate.plusDays(7), a);
        Long expired = book(minDate.plusDays(9), minDate.plusDays(11), a);
        expire(expired);
        book(maxDate.minusDays(1), maxDate.plusDays(3), a);

        List<String> viaGet = getRanges(a);
        List<String> viaPost = postRanges(a).get(a.getId());

        assertEquals(viaGet, viaPost);
        assertEquals(List.of(r(minDate, minDate.plusDays(1)), r(minDate.plusDays(4), minDate.plusDays(7)),
                r(maxDate.minusDays(1), maxDate)), viaGet);
    }

    @Test
    @DisplayName("READ-09 findAvailable / countAvailableByRoomTypeIds with expired Pending -> room counts as free")
    void read09_expiredPendingIsFree() throws Exception {
        LocalDate in = D;
        LocalDate out = D.plusDays(2);
        Long expired = book(in, out, a);
        expire(expired);
        book(in, out, b); // active -> b busy

        LocalDateTime now = LocalDateTime.now();
        List<Long> free = roomRepository.findAvailable(type.getId(), null, in, out, now).stream().map(Room::getId).toList();
        assertTrue(free.contains(a.getId()), "expired Pending must not block: " + free);
        assertFalse(free.contains(b.getId()), free.toString());
        assertTrue(free.contains(c.getId()));

        long count = 0;
        for (Object[] row : roomRepository.countAvailableByRoomTypeIds(List.of(type.getId()), in, out, now)) {
            count = ((Number) row[1]).longValue();
        }
        assertEquals(2, count);
    }

    @Test
    @DisplayName("READ-10 search range starting on another booking's checkout day -> room free")
    void read10_checkoutDayIsFree() throws Exception {
        book(D, D.plusDays(3), a);
        LocalDateTime now = LocalDateTime.now();

        List<Long> free = roomRepository.findAvailable(type.getId(), null, D.plusDays(3), D.plusDays(5), now)
                .stream().map(Room::getId).toList();
        assertTrue(free.contains(a.getId()), free.toString());
        List<Long> busy = roomRepository.findAvailable(type.getId(), null, D.plusDays(2), D.plusDays(5), now)
                .stream().map(Room::getId).toList();
        assertFalse(busy.contains(a.getId()), busy.toString());
    }

    @Test
    @DisplayName("READ-11 delete a room that still has active future calendar rows -> 409")
    void read11_deleteRoomWithHeldNights409() throws Exception {
        Long id = book(D, D.plusDays(2), a);
        User manager = new User();
        manager.setEmail(EMAIL_PREFIX + tag + "@miniota.com");
        manager.setFullName("RCal manager");
        manager.setHotel(hotel);
        manager = userRepository.save(manager);
        Long managerId = manager.getId();

        try (MockedStatic<JwtUtils> jwt = Mockito.mockStatic(JwtUtils.class)) {
            jwt.when(JwtUtils::getIdUserLogin).thenReturn(managerId);

            Confict active = assertThrows(Confict.class, () -> roomService.delete(a.getId(), false));
            assertEquals("Room has upcoming bookings and cannot be deleted", active.getErrors().get(0));

            // Once the hold has expired the "upcoming" check no longer fires (the
            // booking history check still refuses, with its own message).
            expire(id);
            Confict history = assertThrows(Confict.class, () -> roomService.delete(a.getId(), false));
            assertNotEquals("Room has upcoming bookings and cannot be deleted", history.getErrors().get(0));
        }
        assertTrue(roomRepository.findById(a.getId()).isPresent());
    }
}
