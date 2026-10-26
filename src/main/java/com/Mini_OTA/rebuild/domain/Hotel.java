package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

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
    // Giá phòng trung bình (VNĐ) — KHÔNG cho sửa tay, RoomService tự tính lại
    // (AVG price của toàn bộ room thuộc hotel này) mỗi khi 1 room được
    // thêm/sửa giá/xoá, xem RoomService.recalculateAveragePrice. null nếu
    // hotel chưa có room nào (vd. 400 "test hotel" seed) — FE tự ẩn badge giá
    // khi null, không hiện "0 ₫".
    private BigDecimal averagePrice;
    private String createdBy;
    private Instant createdAt;
    private String updatedBy;
    private Instant updatedAt;
    @ManyToOne
    @JoinColumn(name = "ward_id")
    private Ward ward;

    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    private List<Room> rooms;
    // Khai báo SAU rooms: xoá hotel thì Hibernate cascade theo thứ tự field —
    // phòng (đang trỏ tới loại phòng) phải xoá trước loại phòng.
    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<RoomType> roomTypes;
    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    List<Review> reviews;

    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<User> users;

    // discounts.hotel_id bắt buộc — xoá hotel thì xoá luôn khuyến mãi của nó.
    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Discounts> discounts;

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
