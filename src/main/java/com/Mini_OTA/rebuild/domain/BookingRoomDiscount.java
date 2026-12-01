package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

// Snapshot 1 discount đã áp cho 1 phòng trong 1 booking
// (docs/modules/Discount/DISCOUNT_API.md mục 5, rooms[].discounts[]).
// Sửa/xoá discount sau đó KHÔNG đổi các field ở đây; xoá discount chỉ làm
// discount_id về null (DiscountService.delete).
@Entity
@Table(name = "booking_room_discounts")
@Getter
@Setter
public class BookingRoomDiscount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_room_id", nullable = false)
    @JsonIgnore
    private BookingRoom bookingRoom;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "discount_id")
    @JsonIgnore
    private Discounts discount;

    // Giữ riêng id gốc để vẫn trả discountId sau khi discount bị xoá.
    @Column(name = "original_discount_id")
    private Long originalDiscountId;

    @Column(name = "name", length = 50)
    private String name;

    @Column(name = "discount_value")
    private BigDecimal discountValue;

    @Column(name = "discount_unit")
    @Enumerated(EnumType.STRING)
    private DiscountUnit discountUnit;

    @Column(name = "nights")
    private Integer nights;

    @Column(name = "amount")
    private BigDecimal amount;
}
