package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

// 1 discount = 1 chương trình khuyến mãi của 1 hotel (đặc tả: wen-go/docs/DISCOUNT_API.md
// mục 1): tên tag + mức giảm + khoảng ngày + danh sách phòng. rooms rỗng = áp cho MỌI
// phòng của hotel (kể cả phòng tạo sau). Thuộc về hotel, không thuộc user tạo ra nó —
// owner và staff cùng hotel quản lý chung; createdBy chỉ để ghi vết.
@Entity
@Table(name = "discounts")
@Getter
@Setter
public class Discounts {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DiscountID")
    private Long id;

    @Column(name = "Name", length = 50, nullable = false)
    private String name;

    @Column(name = "DiscountValue", nullable = false)
    private BigDecimal discountValue;

    @Column(name = "DiscountUnit", nullable = false)
    @Enumerated(EnumType.STRING)
    private DiscountUnit unit;

    // Tính theo từng đêm ở, 2 đầu bao gồm: endDate là đêm cuối được giảm.
    @Column(name = "StartDate", nullable = false)
    private LocalDate startDate;

    @Column(name = "EndDate", nullable = false)
    private LocalDate endDate;

    @Column(name = "Active", nullable = false)
    private Boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @ManyToMany
    @JoinTable(name = "discount_rooms",
            joinColumns = @JoinColumn(name = "discount_id"),
            inverseJoinColumns = @JoinColumn(name = "room_id"))
    private Set<Room> rooms = new HashSet<>();

    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

    @PrePersist
    public void prePersist() {
        this.createdBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.createdAt = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.updatedAt = Instant.now();
    }
}
