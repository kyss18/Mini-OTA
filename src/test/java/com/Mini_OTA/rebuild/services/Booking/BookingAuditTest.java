package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

// Booking @PrePersist/@PreUpdate: JWT -> email người gọi; không JWT (cron,
// webhook) -> "System"; tạo bởi khách vãng lai -> guestEmail.
public class BookingAuditTest {
    private MockedStatic<JwtUtils> jwt;

    @BeforeEach
    void setUp() {
        jwt = Mockito.mockStatic(JwtUtils.class);
    }

    @AfterEach
    void tearDown() {
        jwt.close();
    }

    @Test
    void create_loggedInUser_createdByEmail() {
        jwt.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.of("alice@x.com"));
        Booking booking = new Booking();

        booking.prePersist();

        assertEquals("alice@x.com", booking.getCreatedBy());
        assertNotNull(booking.getCreatedAt());
        assertNull(booking.getUpdatedBy());
        assertNull(booking.getUpdatedAt());
    }

    @Test
    void create_guestWithoutJwt_createdByGuestEmail() {
        jwt.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());
        Booking booking = new Booking();
        booking.setGuestEmail("guest@x.com");

        booking.prePersist();

        assertEquals("guest@x.com", booking.getCreatedBy());
    }

    @Test
    void create_noJwtNoGuestEmail_createdBySystem() {
        jwt.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());
        Booking booking = new Booking();

        booking.prePersist();

        assertEquals(Booking.SYSTEM_ACTOR, booking.getCreatedBy());
    }

    @Test
    void update_ownerCancels_updatedByOwnerEmail() {
        jwt.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.of("owner@hotel.com"));
        Booking booking = new Booking();
        booking.setCreatedBy("alice@x.com");

        booking.preUpdate();

        assertEquals("owner@hotel.com", booking.getUpdatedBy());
        assertNotNull(booking.getUpdatedAt());
        assertEquals("alice@x.com", booking.getCreatedBy());
    }

    @Test
    void update_cronWithoutJwt_updatedBySystem() {
        jwt.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());
        Booking booking = new Booking();
        booking.setGuestEmail("guest@x.com");

        booking.preUpdate();

        assertEquals(Booking.SYSTEM_ACTOR, booking.getUpdatedBy());
        assertNotNull(booking.getUpdatedAt());
    }
}
