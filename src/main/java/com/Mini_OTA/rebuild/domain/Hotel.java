package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name="hotels")
public class Hotel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String address;
    private String image;
    private String latitude;
    private String longitude;
    // Giá phòng trung bình (VNĐ) — KHÔNG cho sửa tay, tự tính lại = AVG(price)
    // của các Room thuộc hotel này mỗi khi 1 phòng được tạo/đổi giá/xoá
    // (RoomService.recalculateAveragePrice). null nếu hotel chưa có phòng nào
    // — FE tự ẩn badge giá khi null, không hiện "0 ₫".
    private BigDecimal averagePrice;
    private String createdBy;
    private Instant createdAt;
    private String updatedBy;
    private Instant updatedAt;
    @ManyToOne
    @JoinColumn(name = "ward_id")
    private Ward ward;

    // Xoá hotel: Hibernate cascade theo thứ tự tên thuộc tính ("roomTypes" trước
    // "rooms"), KHÔNG theo thứ tự khai báo -> service phải xoá phòng trước
    // (RoomService.deleteRoomsOfHotel), nếu không room.room_type_id bị set NULL -> 500.
    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Room> rooms;

    // Loại phòng riêng của hotel. Xoá hotel thì xoá luôn loại phòng (cùng ảnh
    // của loại phòng); xoá loại phòng lẻ thì đi qua RoomTypeService (chặn 409).
    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<RoomType> roomTypes;

    // Tiện nghi chung của hotel — chỉ scope = HOTEL (AmenityService.setHotelAmenities).
    // Trả ra ngoài qua ResHotelDTo.amenities, không serialize thẳng entity.
    @ManyToMany
    @JoinTable(name = "hotel_amenities",
            joinColumns = @JoinColumn(name = "hotel_id"),
            inverseJoinColumns = @JoinColumn(name = "amenity_id"))
    @JsonIgnore
    private Set<Amenities> amenities = new HashSet<>();
    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    List<Review> reviews;

    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<User> users;

    // Booking của hotel — KHÔNG cascade: lịch sử booking không bao giờ bị xoá
    // theo hotel (HotelService.delete_hotel chặn 409 khi hotel còn booking).
    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Booking> bookings;

    // Đã bỏ hẳn @OneToOne user_id ở đây — 1 hotel có thể có NHIỀU
    // owner/staff (Manager/Staff/Reception), 1 nhân viên chỉ thuộc đúng 1
    // hotel, nên khoá ngoại đúng ra phải nằm ở bên "nhiều" (User.hotel),
    // không phải ở đây. Xem User.hotel.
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
