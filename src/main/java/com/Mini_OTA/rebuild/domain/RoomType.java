package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Loại phòng CỦA 1 hotel (không còn là nhãn dùng chung toàn hệ thống). Sức
// chứa, chính sách, mô tả, thumbnail và tiện nghi nằm ở đây; giá và ảnh nằm
// ở từng Room (docs/modules/Room/remake-entity.md).
// Dùng @Getter/@Setter thay cho @Data: equals/hashCode/toString của Lombok sẽ
// đi vòng qua rooms/amenities -> lặp vô hạn hoặc kéo lazy collection.
// hibernateLazyInitializer/handler: bỏ qua field của proxy khi Room (wishlist,
// review) serialize thẳng entity kèm roomType đang là proxy LAZY.
@Entity
@Table(name = "room_types",
        uniqueConstraints = @UniqueConstraint(name = "uk_room_types_hotel_name", columnNames = {"hotel_id", "name"}))
@Getter
@Setter
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class RoomType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Integer capacity;

    @Column(nullable = false)
    private Boolean allowSmoking = false;
    @Column(nullable = false)
    private Boolean allowPets = false;
    @Column(nullable = false)
    private Boolean cancellationPolicy = false;

    @Column(length = 2000)
    private String description;

    @Column(length = 500)
    private String thumbnail;

    private String createdBy;
    private Instant createdAt;
    private String updatedBy;
    private Instant updatedAt;

    // hotel_id NOT NULL — mỗi hotel tự định nghĩa loại phòng của mình. Không
    // bao giờ lấy từ request: service gán theo hotel của manager đang đăng nhập.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id", nullable = false)
    @JsonIgnore
    private Hotel hotel;

    // Chỉ nhận tiện nghi scope = ROOM (RoomTypeService kiểm tra). Set -> khoá
    // chính ghép (room_type_id, amenity_id) ở bảng trung gian.
    @ManyToMany
    @JoinTable(name = "room_type_amenities",
            joinColumns = @JoinColumn(name = "room_type_id"),
            inverseJoinColumns = @JoinColumn(name = "amenity_id"))
    private Set<Amenities> amenities = new HashSet<>();

    // KHÔNG cascade REMOVE: xoá loại phòng còn phòng/booking -> 409 ở service,
    // không bao giờ tự xoá phòng hay lịch sử booking theo.
    @OneToMany(mappedBy = "roomType")
    @JsonIgnore
    private List<Room> rooms;

    // Tag khuyến mãi hiển thị cho khách — KHÔNG phải cột DB. Discount vẫn gắn
    // theo Room (bảng discount_rooms), RoomTypeService gom tag của các phòng
    // thuộc loại này. Chưa đổ thì là [] chứ không null.
    // TODO: chuyển Discount sang gắn theo RoomType (ngoài phạm vi đợt refactor này).
    @Transient
    private List<ResDiscountTagDTO> discounts = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.createdBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.createdAt = Instant.now();
    }

    @PreUpdate
    public void updateDate() {
        this.updatedBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.updatedAt = Instant.now();
    }
}
