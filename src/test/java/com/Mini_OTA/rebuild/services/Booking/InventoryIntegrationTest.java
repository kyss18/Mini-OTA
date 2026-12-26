package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class InventoryIntegrationTest extends RoomCalendarFixture {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtUtils jwtUtils;

    private User owner;

    @BeforeEach
    void createOwner() {
        owner = newUser("ROLE_OWNER", hotel);
    }

    @AfterEach
    void deleteUsers() {
        jdbc.update("DELETE FROM users WHERE email LIKE ?", EMAIL_PREFIX + "%");
    }

    private User newUser(String roleName, Hotel userHotel) {
        User user = new User();
        user.setEmail(EMAIL_PREFIX + UUID.randomUUID() + "@example.com");
        user.setFullName("Inventory IT");
        user.setRoleEntity(roleRepository.findByRoleName(roleName).orElseThrow());
        user.setHotel(userHotel);
        return userRepository.save(user);
    }

    private MvcResult call(User user, String from, String to) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/manager/inventory");
        if (from != null) {
            request.param("from", from);
        }
        if (to != null) {
            request.param("to", to);
        }
        if (user != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtils.createAccessToken(user));
        }
        return mockMvc.perform(request).andReturn();
    }

    private int status(User user, String from, String to) throws Exception {
        return call(user, from, to).getResponse().getStatus();
    }

    private JsonNode inventory(LocalDate from, LocalDate to) throws Exception {
        MvcResult result = call(owner, from.toString(), to.toString());
        String raw = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertEquals(200, result.getResponse().getStatus(), raw);
        return JSON.readTree(raw).get("data");
    }

    private static void assertDay(JsonNode day, LocalDate date, long total, long held, long maintenance, long available) {
        assertEquals(date.toString(), day.get("date").asText());
        assertEquals(List.of(total, held, maintenance, available), List.of(day.get("total").asLong(),
                day.get("held").asLong(), day.get("maintenance").asLong(), day.get("available").asLong()), day.toString());
    }

    @Test
    void bookingHoldsItsNights_butNotTheCheckoutDay() throws Exception {
        book(D, D.plusDays(2), a, b);

        JsonNode data = inventory(D.minusDays(1), D.plusDays(2));

        assertEquals(1, data.size());
        assertEquals(type.getId(), data.get(0).get("roomTypeId").asLong());
        assertEquals(type.getName(), data.get(0).get("name").asText());
        JsonNode days = data.get(0).get("days");
        assertEquals(4, days.size());
        assertDay(days.get(0), D.minusDays(1), 3, 0, 0, 3);
        assertDay(days.get(1), D, 3, 2, 0, 1);
        assertDay(days.get(2), D.plusDays(1), 3, 2, 0, 1);
        assertDay(days.get(3), D.plusDays(2), 3, 0, 0, 3);
    }

    @Test
    void maintenanceRoom_countsAsHeldOnlyWhileAGuestHoldsIt() throws Exception {
        book(D, D.plusDays(1), a);
        a.setStatus(RoomStatus.MAINTENANCE);
        roomRepository.save(a);

        JsonNode days = inventory(D, D.plusDays(1)).get(0).get("days");

        assertDay(days.get(0), D, 3, 1, 0, 2);
        assertDay(days.get(1), D.plusDays(1), 3, 0, 1, 2);
    }

    @Test
    void expiredPendingBooking_isNotHeld() throws Exception {
        expire(book(D, D.plusDays(1), a));

        assertDay(inventory(D, D).get(0).get("days").get(0), D, 3, 0, 0, 3);
    }

    @Test
    void otherHotelsAreNotCounted_andEmptyTypeIsListed() throws Exception {
        RoomType empty = newType(hotel, "EMPTY");
        book(D, D.plusDays(1), x);

        JsonNode data = inventory(D, D);

        assertEquals(2, data.size());
        assertDay(data.get(0).get("days").get(0), D, 3, 0, 0, 3);
        assertEquals(empty.getId(), data.get(1).get("roomTypeId").asLong());
        assertDay(data.get(1).get("days").get(0), D, 0, 0, 0, 0);
    }

    @Test
    void badDates_return400() throws Exception {
        String from = D.toString();
        assertEquals(400, status(owner, from, null));
        assertEquals(400, status(owner, null, from));
        assertEquals(400, status(owner, "20-12-2026", from));
        assertEquals(400, status(owner, from, D.minusDays(1).toString()));
        assertEquals(400, status(owner, from, D.plusDays(62).toString()));
        assertEquals(200, status(owner, from, D.plusDays(61).toString()));
    }

    @Test
    void accessRules() throws Exception {
        String day = D.toString();
        assertEquals(401, status(null, day, day));
        assertEquals(403, status(newUser("CUSTOMER", hotel), day, day));
        assertEquals(403, status(newUser("ROLE_OWNER", null), day, day));
        assertEquals(200, status(newUser("ROLE_STAFF", hotel), day, day));
    }
}
