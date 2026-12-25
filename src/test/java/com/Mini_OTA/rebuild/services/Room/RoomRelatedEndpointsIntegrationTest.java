package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.repository.ReviewRepository;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;


// Các endpoint KHÁC bị ảnh hưởng khi Room mất name/price/thumbnail (chuyển sang
// RoomType): wishlist, review, my-bookings, xoá view, xoá hotel, media ROOM_TYPE.
// Kiểm tra serialize không lặp vô hạn / không lỗi lazy và dữ liệu đọc đúng từ RoomType.
@Tag("mysql")
class RoomRelatedEndpointsIntegrationTest extends RoomFixture {

    @Autowired private ReviewRepository reviewRepository;

    private RoomType deluxeA;
    private Room room101;

    @BeforeEach
    void data() {
        deluxeA = newType(hotelA, "Deluxe", "1200000", roomWifi);
        deluxeA.setThumbnail("https://example.com/deluxe.jpg");
        deluxeA = roomTypeRepository.save(deluxeA);
        room101 = newRoom(deluxeA, "101", seaView);
    }

    @Test
    void wishlist_returnsRoomWithRoomType_andNoRecursion() throws Exception {
        Resp add = post("/api/v1/wishlist/rooms/" + room101.getId(), customer, null);
        assertTrue(add.status() == 200 || add.status() == 201, add.toString());

        Resp list = get("/api/v1/wishlist", customer);
        assertStatus(200, list);
        JsonNode room = list.data().get(0).get("room");
        assertEquals(room101.getId(), room.get("id").asLong());
        assertEquals("101", room.get("roomNumber").asText());
        JsonNode type = room.get("roomType");
        assertNotNull(type, list.raw());
        assertEquals(uname("Deluxe"), type.get("name").asText());
        assertMoney("1200000", type.get("price"), "roomType.price");
        assertNull(room.get("price"), "price lives on RoomType");
        assertNull(type.get("hotel"));
        assertNull(type.get("rooms"));
        assertTrue(room.get("discounts").isArray());
        assertNull(room.get("hotel"));
        assertNull(room.get("bookingRooms"));
    }

    @Test
    void roomReviews_serializeRoomWithRoomType() throws Exception {
        Review review = new Review();
        review.setRating(5);
        review.setComment("great");
        review.setUser(customer);
        review.setRoom(room101);
        review.setHotel(hotelA);
        reviewRepository.save(review);

        Resp r = get("/api/v1/rooms/" + room101.getId() + "/reviews", null);
        assertStatus(200, r);
        JsonNode room = r.data().get(0).get("room");
        assertEquals("101", room.get("roomNumber").asText());
        assertEquals(uname("Deluxe"), room.get("roomType").get("name").asText());

        Resp h = get("/api/v1/hotels/" + hotelA.getId() + "/reviews", null);
        assertStatus(200, h);
        assertEquals(1, h.data().size());
        assertNull(h.data().get(0).get("hotel").get("rooms"));
        assertNull(h.data().get(0).get("hotel").get("roomTypes"));
    }

    @Test
    void myBookings_roomNameAndThumbnailComeFromRoomType() throws Exception {
        Booking b = newBooking(room101, LocalDate.now().plusDays(5), LocalDate.now().plusDays(6), PaymentStatus.Completed);
        jdbc.update("UPDATE bookings SET userid = ? WHERE id = ?", customer.getId(), b.getId());

        Resp r = get("/api/v1/bookings/me", customer);
        assertStatus(200, r);
        JsonNode room = r.data().get(0).get("bookingRooms").get(0).get("room");
        assertEquals(room101.getId(), room.get("id").asLong());
        assertEquals(uname("Deluxe") + " - 101", room.get("name").asText());
        assertEquals("https://example.com/deluxe.jpg", room.get("thumbnail").asText());
    }

    @Test
    void deleteView_unlinksRooms_andReturnsTheirIds() throws Exception {
        Resp r = delete("/api/v1/view/" + seaView.getId(), admin);
        assertStatus(200, r);
        assertEquals(List.of(room101.getId()), ids(r.data()));
        assertEquals(0, count("SELECT COUNT(*) FROM views WHERE id = ?", seaView.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM room_views WHERE room_id = ?", room101.getId()));
        assertEquals(1, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room101.getId()));
    }

    @Test
    void deleteHotel_withBookings_returns409() throws Exception {
        newBooking(room101, LocalDate.now().plusDays(5), LocalDate.now().plusDays(6), PaymentStatus.Completed);
        assertStatus(409, delete("/api/v1/hotels/" + hotelA.getId(), admin));
        assertEquals(1, count("SELECT COUNT(*) FROM hotels WHERE id = ?", hotelA.getId()));
    }

    @Test
    void deleteHotel_withoutBookings_removesRoomsRoomTypesAndLinks() throws Exception {
        Hotel hotelC = newHotel("C");
        RoomType t = newType(hotelC, "Deluxe", "500000", roomWifi);
        Room r = newRoom(t, "101", cityView);
        jdbc.update("INSERT INTO hotel_amenities (hotel_id, amenity_id) VALUES (?, ?)", hotelC.getId(), hotelPool.getId());

        Resp resp = delete("/api/v1/hotels/" + hotelC.getId(), admin);
        assertStatus(200, resp);
        assertEquals(0, count("SELECT COUNT(*) FROM hotels WHERE id = ?", hotelC.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM rooms WHERE id = ?", r.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM room_types WHERE id = ?", t.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM room_views WHERE room_id = ?", r.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM room_type_amenities WHERE room_type_id = ?", t.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM hotel_amenities WHERE hotel_id = ?", hotelC.getId()));
        assertEquals(1, count("SELECT COUNT(*) FROM amenities WHERE id = ?", roomWifi.getId()), "amenity itself kept");
    }

    @Test
    void mediaPresign_roomTypeOnlySupportsThumbnail() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ownerType", "ROOM_TYPE");
        body.put("ownerId", deluxeA.getId());
        body.put("kind", "PANORAMA");
        body.put("contentType", "image/jpeg");
        body.put("fileSize", 1000);
        Resp r = post("/api/v1/media/presign", managerA, body);
        assertStatus(400, r);
        assertTrue(r.raw().contains("THUMBNAIL"), r.toString());
    }

    // POST /api/v1/bookings (khách vãng lai) — giá/đêm lấy từ RoomType.
    private Resp book(Room room, LocalDate in, LocalDate out) throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("roomIds", List.of(room.getId()));
        m.put("checkIn", in.toString());
        m.put("checkOut", out.toString());
        m.put("guestFullName", "Room IT Guest");
        m.put("guestEmail", EMAIL_PREFIX + tag + ".guest@miniota.com");
        m.put("guestPhone", "0900000000");
        MvcResult res = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/bookings")
                .characterEncoding(StandardCharsets.UTF_8)
                .header("Idempotency-Key", "rmit-" + UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(JSON.writeValueAsString(m))).andReturn();
        String raw = res.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return new Resp(res.getResponse().getStatus(), JSON.readTree(raw), raw);
    }

    @Test
    void booking_pricesFromRoomType_andNamesRoomByTypeAndNumber() throws Exception {
        LocalDate in = LocalDate.now().plusDays(10);
        Resp r = book(room101, in, in.plusDays(2));
        assertStatus(201, r);
        assertMoney("2400000", r.data().get("subtotalAmount"), "subtotal = 2 nights x RoomType.price");
        JsonNode line = r.data().get("rooms").get(0);
        assertMoney("1200000", line.get("pricePerNight"), "pricePerNight");
        assertEquals(uname("Deluxe") + " - 101", line.get("roomName").asText());
    }

    @Test
    void booking_roomUnderMaintenance_isRejected409() throws Exception {
        Room maintenance = newRoom(deluxeA, "102", RoomStatus.MAINTENANCE);
        LocalDate in = LocalDate.now().plusDays(10);
        Resp r = book(maintenance, in, in.plusDays(1));
        assertStatus(409, r);
        assertTrue(errors(r).stream().anyMatch(e -> e.contains("maintenance")), r.toString());
        assertEquals(0, count("SELECT COUNT(*) FROM booking_rooms WHERE room_id = ?", maintenance.getId()));
    }

    // Loại phòng cũ chưa có giá: trước đây giá null -> 0 -> payable 0 -> Completed (ở miễn phí).
    @Test
    void booking_roomTypeWithoutPrice_isRejected409() throws Exception {
        jdbc.update("UPDATE room_types SET price = NULL WHERE id = ?", room101.getRoomType().getId());
        LocalDate in = LocalDate.now().plusDays(10);
        Resp r = book(room101, in, in.plusDays(1));
        assertStatus(409, r);
        assertTrue(errors(r).stream().anyMatch(e -> e.contains("has no price yet")), r.toString());
        assertEquals(0, count("SELECT COUNT(*) FROM booking_rooms WHERE room_id = ?", room101.getId()));
    }
}
