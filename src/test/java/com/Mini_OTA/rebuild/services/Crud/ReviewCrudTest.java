package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.domain.Review;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.User;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

// CrudServicesTest.md §7 — ReviewService, /api/v1/reviews/{id}, /api/v1/hotels/{id}/reviews,
// /api/v1/rooms/{id}/reviews.
@Tag("mysql")
class ReviewCrudTest extends CrudFixture {

    private Map<String, Object> body(Integer rating, String comment) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (rating != null) m.put("rating", rating);
        if (comment != null) m.put("comment", comment);
        return m;
    }

    private User otherCustomer() {
        return newUser(customerRole, null);
    }

    private User roleAdminUser() {
        return newUser(seededRole("ROLE_ADMIN"), null);
    }

    // A user whose id is <= 127 (Long cache range): inserted with an explicit free id.
    private User userWithSmallId() {
        List<Long> taken = jdbc.queryForList("SELECT id FROM users WHERE id < 128", Long.class);
        Long free = null;
        for (long id = 127; id >= 1; id--) {
            if (!taken.contains(id)) {
                free = id;
                break;
            }
        }
        assumeTrue(free != null, "no free user id <= 127");
        String email = nextEmail();
        jdbc.update("INSERT INTO users (id, email, full_name, phone, user_name, password, role_id, token_version, require_password_change) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, 0, 0)",
                free, email, "Small Id", "0900000000", "crudit_small_" + tag,
                passwordEncoder.encode("123456"), customerRole.getId());
        return userRepository.findById(free).orElseThrow();
    }

    @Test
    void RV_01_createHotelAndRoomReview_authorIsLoggedInUser() throws Exception {
        Resp h = post("/api/v1/hotels/" + hotelA.getId() + "/reviews", customer, body(5, "great"));
        assertStatus(200, h);
        long hid = h.data().get("id").asLong();
        Map<String, Object> hrow = row("SELECT user_id, hotel_id, room_id, rating, comment FROM reviews WHERE id = ?", hid);
        assertEquals(customer.getId(), ((Number) hrow.get("user_id")).longValue());
        assertEquals(hotelA.getId(), ((Number) hrow.get("hotel_id")).longValue());
        assertNull(hrow.get("room_id"));

        Room room = newRoom(newType(hotelA, "T"), "101");
        Resp rr = post("/api/v1/rooms/" + room.getId() + "/reviews", customer, body(4, "nice room"));
        assertStatus(200, rr);
        Map<String, Object> rrow = row("SELECT user_id, room_id FROM reviews WHERE id = ?", rr.data().get("id").asLong());
        assertEquals(customer.getId(), ((Number) rrow.get("user_id")).longValue());
        assertEquals(room.getId(), ((Number) rrow.get("room_id")).longValue());
    }

    @Test
    void RV_02_create_unknownHotelOrRoom_returns404() throws Exception {
        long before = count("SELECT COUNT(*) FROM reviews WHERE user_id = ?", customer.getId());
        assertError(404, "Hotel not found", post("/api/v1/hotels/987654321/reviews", customer, body(5, "x")));
        assertError(404, "Room not found", post("/api/v1/rooms/987654321/reviews", customer, body(5, "x")));
        assertEquals(before, count("SELECT COUNT(*) FROM reviews WHERE user_id = ?", customer.getId()));
    }

    @Test
    void RV_03_ownerUpdates_userIdUpTo127_succeeds() throws Exception {
        User small = userWithSmallId();
        assertTrue(small.getId() <= 127);
        Review review = newReview(small, hotelA, null, 3, "ok");
        Resp r = patch("/api/v1/reviews/" + review.getId(), small, body(5, "better"));
        assertStatus(200, r);
        assertEquals(5, count("SELECT rating FROM reviews WHERE id = ?", review.getId()));
    }

    // [BUG] fixed by the refactor (Objects.equals instead of Long reference compare).
    @Test
    void RV_04_ownerUpdates_userIdAbove127_succeeds() throws Exception {
        assertTrue(customer.getId() > 127, "fixture user ids are expected above 127, was " + customer.getId());
        Review review = newReview(customer, hotelA, null, 3, "ok");
        Resp r = patch("/api/v1/reviews/" + review.getId(), customer, body(4, "edited"));
        assertStatus(200, r);
        assertEquals("edited", jdbc.queryForObject("SELECT comment FROM reviews WHERE id = ?", String.class, review.getId()));
    }

    @Test
    void RV_05_otherUserUpdates_returns403() throws Exception {
        Review review = newReview(customer, hotelA, null, 3, "mine");
        Resp r = patch("/api/v1/reviews/" + review.getId(), otherCustomer(), body(1, "hacked"));
        assertStatus(403, r);
        assertEquals("mine", jdbc.queryForObject("SELECT comment FROM reviews WHERE id = ?", String.class, review.getId()));
    }

    @Test
    void RV_06_adminUpdatesOthersReview_returns403() throws Exception {
        Review review = newReview(customer, hotelA, null, 3, "mine");
        Resp r = patch("/api/v1/reviews/" + review.getId(), roleAdminUser(), body(1, "admin edit"));
        assertStatus(403, r);
        assertEquals("mine", jdbc.queryForObject("SELECT comment FROM reviews WHERE id = ?", String.class, review.getId()));
    }

    @Test
    void RV_07_updateOnlyComment_ratingKept() throws Exception {
        Review review = newReview(customer, hotelA, null, 4, "before");
        Resp r = patch("/api/v1/reviews/" + review.getId(), customer, body(null, "after"));
        assertStatus(200, r);
        Map<String, Object> row = row("SELECT rating, comment FROM reviews WHERE id = ?", review.getId());
        assertEquals(4, ((Number) row.get("rating")).intValue());
        assertEquals("after", row.get("comment"));
    }

    @Test
    void RV_08_updateOnlyRating_commentKept() throws Exception {
        Review review = newReview(customer, hotelA, null, 4, "keep me");
        Resp r = patch("/api/v1/reviews/" + review.getId(), customer, body(2, null));
        assertStatus(200, r);
        Map<String, Object> row = row("SELECT rating, comment FROM reviews WHERE id = ?", review.getId());
        assertEquals(2, ((Number) row.get("rating")).intValue());
        assertEquals("keep me", row.get("comment"));
    }

    @Test
    void RV_09_ownerDeletes_succeeds() throws Exception {
        Review review = newReview(customer, hotelA, null, 4, "bye");
        assertStatus(200, delete("/api/v1/reviews/" + review.getId(), customer));
        assertEquals(0, count("SELECT COUNT(*) FROM reviews WHERE id = ?", review.getId()));
    }

    @Test
    void RV_10_adminDeletesOthersReview_succeeds() throws Exception {
        Review review = newReview(customer, hotelA, null, 1, "spam");
        assertStatus(200, delete("/api/v1/reviews/" + review.getId(), roleAdminUser()));
        assertEquals(0, count("SELECT COUNT(*) FROM reviews WHERE id = ?", review.getId()));
    }

    @Test
    void RV_11_otherUserDeletes_returns403() throws Exception {
        Review review = newReview(customer, hotelA, null, 4, "stay");
        assertStatus(403, delete("/api/v1/reviews/" + review.getId(), otherCustomer()));
        assertEquals(1, count("SELECT COUNT(*) FROM reviews WHERE id = ?", review.getId()));
    }

    @Test
    void RV_12_unknownId_readUpdateDelete_return404() throws Exception {
        String url = "/api/v1/reviews/987654321";
        assertError(404, "Review not found", get(url, null));
        assertError(404, "Review not found", patch(url, customer, body(3, "x")));
        assertError(404, "Review not found", delete(url, customer));
    }
}
