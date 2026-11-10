package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "booking_rooms")
@Data
public class BookingRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    @JsonIgnore
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "PricePerNight", nullable = false)
    private BigDecimal pricePerNight;

    // Snapshot lúc tạo booking: tổng tiền giảm cả kỳ ở của phòng này
    // (docs/modules/Discount/DISCOUNT_API.md mục 5). null = booking cũ.
    @Column(name = "DiscountAmount")
    private BigDecimal discountAmount;

    // Discount "chính" của phòng (cái giảm nhiều tiền nhất trong các discount
    // đã áp) — chi tiết đủ từng discount nằm ở appliedDiscounts. Nullable:
    // xoá discount thì về null (DiscountService.delete), tên vẫn giữ ở
    // discountName.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "discount_id")
    @JsonIgnore
    private Discounts discount;

    @Column(name = "DiscountName", length = 50)
    private String discountName;

    // Mỗi discount đã áp cho phòng này (1 phòng có thể nhận nhiều discount ở
    // các đêm khác nhau) — snapshot tên/giá trị/đơn vị/số đêm/số tiền.
    @OneToMany(mappedBy = "bookingRoom", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<BookingRoomDiscount> appliedDiscounts = new ArrayList<>();

    // Giá từng đêm (snapshot lúc tạo booking), theo thứ tự ngày.
    @OneToMany(mappedBy = "bookingRoom", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("nightDate ASC")
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<BookingRoomNight> nights = new ArrayList<>();
}
