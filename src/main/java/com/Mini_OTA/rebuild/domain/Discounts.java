package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

// docs/modules/Discount/DISCOUNT_API.md — mô hình 1 lớp: 1 discount = tên tag +
// giá trị + đơn vị + khoảng ngày + hotel + danh sách phòng. rooms rỗng = áp
// dụng mọi phòng của hotel (kể cả phòng tạo sau). Bảng discount_details cũ đã
// bỏ (xem DiscountSchemaCleanup).
//
// Các cột mới để nullable ở mức DB: ddl-auto=update thêm cột vào bảng đã có
// dữ liệu cũ, NOT NULL sẽ làm ALTER TABLE lỗi. Bắt buộc hay không do
// DiscountService kiểm tra.
@Entity
@Table(name = "discounts")
@Getter
@Setter
public class Discounts {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DiscountID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id")
    @JsonIgnore
    private Hotel hotel;

    @Column(name = "name", length = 50)
    private String name;

    @Column(name = "DiscountValue", nullable = false)
    private BigDecimal discountValue;

    @Column(name = "DiscountUnit", nullable = false)
    @Enumerated(EnumType.STRING)
    private DiscountUnit discountUnit;

    @Column(name = "start_date")
    private LocalDate startDate;

    // Đêm cuối cùng được giảm (bao gồm).
    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "active")
    private Boolean active;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "discount_rooms",
            joinColumns = @JoinColumn(name = "discount_id"),
            inverseJoinColumns = @JoinColumn(name = "room_id"))
    @BatchSize(size = 50)
    @JsonIgnore
    private Set<Room> rooms = new HashSet<>();

    private Instant createdAt;
    private Instant updatedAt;
    private String createdBy;
    private String updatedBy;

    @PrePersist
    public void prePersist() {
        this.createdBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    public void updateDate() {
        this.updatedBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.updatedAt = Instant.now();
    }
}
