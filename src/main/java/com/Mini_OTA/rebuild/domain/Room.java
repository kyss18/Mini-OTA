package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Phòng VẬT LÝ (101, 102...). Giá/đêm và ảnh nằm ở từng phòng; sức chứa,
// chính sách, mô tả, tiện nghi nằm ở RoomType. Bất biến: room.hotel LUÔN bằng
// room.roomType.hotel — RoomService tự gán hotel = roomType.hotel, không bao
// giờ nhận hotelId từ request.
@Entity
@Table(name = "rooms",
        uniqueConstraints = @UniqueConstraint(name = "uk_rooms_hotel_room_number", columnNames = {"hotel_id", "room_number"}))
@Getter
@Setter
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_number", nullable = false, length = 20)
    private String roomNumber;

    private Integer floor;

    // Giá 1 đêm. Cột DB để nullable để ddl-auto=update thêm được vào bảng đã
    // có dữ liệu (RoomPriceMigration backfill từ room_types.price); request
    // bắt buộc price (ReqRoomDTO / ReqBulkRoomDTO).
    @Column(precision = 17, scale = 2)
    private BigDecimal price;

    // PUT thay toàn bộ danh sách -> orphanRemoval xoá ảnh cũ không còn trong body.
    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<RoomImage> images = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status = RoomStatus.AVAILABLE;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "America/Los_Angeles")
    private Instant createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Instant updatedAt;
    private String createdBy;
    private String updatedBy;

    // Giữ lại room.hotel_id (phi chuẩn hoá) để lọc nhanh theo hotel; chỉ
    // service gán, luôn = roomType.hotel.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id", nullable = false)
    @JsonIgnore
    private Hotel hotel;

    // Trang công khai (wishlist, review trả thẳng entity Room) cần thông tin
    // loại phòng (sức chứa, tiện nghi) — không @JsonIgnore. RoomType.rooms đã
    // @JsonIgnore nên không lặp vô hạn.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    // View là của từng phòng (mỗi phòng có thể nhìn ra hướng khác nhau).
    @ManyToMany
    @JoinTable(name = "room_views", joinColumns = @JoinColumn(name = "room_id"), inverseJoinColumns = @JoinColumn(name = "view_id"))
    @JsonIgnore
    private Set<View> views = new HashSet<>();

    // Tag khuyến mãi hiển thị cho khách (docs/modules/Discount/DISCOUNT_API.md
    // mục 4) — KHÔNG phải cột DB. Service đổ vào trước khi trả Room ra ngoài
    // (wishlist, ...) qua RoomService.attachDiscountTags; chưa đổ thì là [].
    @Transient
    private List<ResDiscountTagDTO> discounts = new ArrayList<>();

    // TODO: chuyển Wishlist/Review sang RoomType (ngoài phạm vi đợt refactor này).
    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Wishlist> wishlist;

    // KHÔNG cascade REMOVE: xoá phòng không được kéo theo lịch sử booking.
    // RoomService.delete chặn 409 khi phòng còn booking.
    // TODO: đặt phòng theo RoomType (khách chọn loại phòng, hệ thống tự xếp phòng).
    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY)
    @JsonIgnore
    private List<BookingRoom> bookingRooms;

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Review> reviews;

    // Tên hiển thị cho khách (booking, tour...) khi Room không còn field name:
    // "<tên loại phòng> - <số phòng>". Static để Jackson không serialize nó;
    // chạm roomType (LAZY) nên phải gọi trong transaction / request đang mở.
    public static String displayName(Room room) {
        if (room == null) {
            return null;
        }
        String typeName = room.getRoomType() == null ? null : room.getRoomType().getName();
        return typeName == null ? room.getRoomNumber() : typeName + " - " + room.getRoomNumber();
    }

    @PrePersist
    public void prePersist() {
        this.createdBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.createdAt = Instant.now();
        if (this.status == null) {
            this.status = RoomStatus.AVAILABLE;
        }
    }

    @PreUpdate
    public void updateDate() {
        this.updatedBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.updatedAt = Instant.now();
    }
}
