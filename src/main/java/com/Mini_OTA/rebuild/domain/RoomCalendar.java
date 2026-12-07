package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.domain.Persistable;

import java.time.LocalDateTime;

// Single source of truth for "which nights of a room are held"
// (docs/modules/Booking/RoomCalendar.md). One row = one held night of one room;
// no row = free. Active = expiresAt null (firm hold) or > now (Pending).
// The (room_id, night_date) primary key is the last guard against double booking.
@Entity
@Table(name = "room_calendar",
        indexes = @Index(name = "idx_room_calendar_booking_room", columnList = "booking_room_id"))
@Getter
@Setter
public class RoomCalendar implements Persistable<RoomCalendarId> {

    @EmbeddedId
    private RoomCalendarId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("roomId")
    @JoinColumn(name = "room_id")
    @JsonIgnore
    private Room room;

    // Deleting a booking_rooms row deletes its calendar rows (derived data, like BookingRoomNight).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_room_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JsonIgnore
    private BookingRoom bookingRoom;

    // NULL = firm hold (PROCESSING / Completed); a value = temporary hold until then (Pending).
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    // The id is always set, so the default save() would merge (SELECT first and
    // silently OVERWRITE another booking's row on a key clash). Force persist so
    // a primary key clash raises an integrity error instead.
    @Transient
    @JsonIgnore
    private boolean newEntity = true;

    @Override
    @JsonIgnore
    public boolean isNew() {
        return newEntity;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.newEntity = false;
    }
}
