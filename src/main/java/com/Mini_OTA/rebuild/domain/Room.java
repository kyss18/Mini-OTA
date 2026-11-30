package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Entity
@Table(name="rooms")
@Getter
@Setter
public class Room {
    @Id
    @jakarta.persistence.GeneratedValue(strategy = jakarta.persistence.GenerationType.IDENTITY)
    private Long id;

    // Room chỉ giữ những gì khác nhau giữa các phòng cùng loại: tên/số phòng,
    // giá, mô tả, ảnh. Sức chứa, chính sách, tiện nghi, hướng nhìn nằm ở RoomType.
    private String name;
    private BigDecimal price;
    private String thumbnail;
    private String description;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss",timezone = "America/Los_Angeles")
    private Instant createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss",timezone = "UTC")
    private Instant updatedAt;
    private String createdBy;

    private String updatedBy;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id")
    @JsonIgnore
    private Hotel hotel;

    @OneToMany(mappedBy = "room",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    private List<RoomImage> images;

    // Trả kèm đầy đủ loại phòng (sức chứa, chính sách, tiện nghi, hướng nhìn) —
    // trang công khai lẫn trang quản lý đọc các thông tin đó qua room.roomType.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id")
    private RoomType roomType;

    @ManyToMany
    @JoinTable(name = "amenities_rooms",joinColumns = @JoinColumn(name = "room_id"),inverseJoinColumns = @JoinColumn(name = "amenities_id"))
    private List<Amenities> amenities;

    @ManyToMany
    @JoinTable(name = "room_views",joinColumns = @JoinColumn(name = "room_id"),inverseJoinColumns = @JoinColumn(name = "view_id"))
    @JsonIgnore
    private List<View> views;

    // Tag khuyến mãi hiển thị cho khách (docs/modules/Discount/DISCOUNT_API.md
    // mục 4) — KHÔNG phải cột DB. Service đổ vào trước khi trả Room ra ngoài
    // (chi tiết hotel, wishlist, ...) qua RoomService.attachDiscountTags;
    // chưa đổ thì là [] chứ không null.
    @Transient
    private List<ResDiscountTagDTO> discounts = new ArrayList<>();

    @OneToMany(mappedBy = "room",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Wishlist> wishlist;

    @OneToMany(mappedBy = "room",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<BookingRoom> bookingRooms;

    @OneToMany(mappedBy = "room",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Review> reviews;
    @PrePersist
    public void prePersist(){
        this.createdBy = JwtUtils.getCurrentUserLogin().orElse("");

        this.createdAt = Instant.now();
    }
    @PreUpdate
    public void updateDate(){
        this.updatedBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.updatedAt=Instant.now();
    }
}
