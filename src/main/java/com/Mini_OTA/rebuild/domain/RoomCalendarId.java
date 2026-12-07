package com.Mini_OTA.rebuild.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

// Primary key of room_calendar: one room x one night (docs/modules/Booking/RoomCalendar.md section 1).
@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class RoomCalendarId implements Serializable {
    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "night_date", nullable = false)
    private LocalDate nightDate;

    public RoomCalendarId(Long roomId, LocalDate nightDate) {
        this.roomId = roomId;
        this.nightDate = nightDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof RoomCalendarId other)) {
            return false;
        }
        return Objects.equals(roomId, other.roomId) && Objects.equals(nightDate, other.nightDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roomId, nightDate);
    }

    @Override
    public String toString() {
        return "RoomCalendarId{" + roomId + ", " + nightDate + "}";
    }
}
