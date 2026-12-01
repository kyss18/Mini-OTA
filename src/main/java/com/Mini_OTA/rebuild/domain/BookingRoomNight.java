package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.math.BigDecimal;
import java.time.LocalDate;

// Snapshot giá TỪNG ĐÊM của 1 phòng trong 1 booking (rooms[].nightly[] của
// ResBookingDTO): giá gốc, số tiền giảm, giá sau giảm và discount đã áp đêm đó.
// Chốt lúc tạo booking; sửa/xoá discount sau đó không đổi các dòng này.
// discountId là id gốc (không phải FK) nên vẫn còn sau khi discount bị xoá.
@Entity
@Table(name = "booking_room_nights")
@Getter
@Setter
public class BookingRoomNight {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ON DELETE CASCADE: xoá booking_rooms (kể cả bằng SQL thô) kéo theo các đêm.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_room_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JsonIgnore
    private BookingRoom bookingRoom;

    @Column(name = "night_date", nullable = false)
    private LocalDate nightDate;

    @Column(name = "price")
    private BigDecimal price;

    @Column(name = "discount_amount")
    private BigDecimal discountAmount;

    @Column(name = "final_price")
    private BigDecimal finalPrice;

    // null = đêm đó không được giảm.
    @Column(name = "discount_id")
    private Long discountId;
}
