package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.Set;


@Entity
@Table(name="users")
@Getter
@Setter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fullName;
    @Column(unique = true)
    private String email;
    private String userName;
    // Bug thật đã xác nhận: User bị trả thô (không qua DTO) ở nhiều chỗ —
    // POST /users/{userId}/roles (đã biết từ trước, xem ADMIN.md) và MỚI PHÁT
    // HIỆN: Review.user KHÔNG @JsonIgnore, nên mọi response review (giờ đã
    // PUBLIC, không cần đăng nhập — xem ReviewController) lộ thẳng password
    // (hash bcrypt) + refreshToken (token còn hiệu lực, dùng lại được để mạo
    // danh) của người viết review cho BẤT KỲ ai gọi API, kể cả chưa đăng
    // nhập. 2 field này không có lý do gì để lộ ra JSON dù ở bất cứ endpoint
    // nào, nên @JsonIgnore thẳng ở entity thay vì vá từng chỗ trả về User thô.
    @JsonIgnore
    private String password;
    private String phone;
    @Enumerated(EnumType.STRING)
    private RoleEnum role;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss",timezone = "America/Los_Angeles")
    private Instant createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss",timezone = "UTC")
    private Instant updatedAt;

    @Column(columnDefinition = "MEDIUMTEXT")
    @JsonIgnore
    private String refreshToken;

    private String createdBy;

    private String updatedBy;

    @OneToMany(mappedBy = "user",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)

    private List<Wishlist> wishlist;

    @OneToMany(mappedBy = "user",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Booking> bookings;

    @OneToMany(mappedBy = "user",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Review> reviews;

    // Role THẬT (cấp quyền qua Role.permissions) — khác field `role` (RoleEnum)
    // phía trên chỉ mang tính hiển thị/cosmetic, không cấp quyền gì. Đổi từ
    // ManyToMany (Set<Role>, bảng trung gian user_roles) sang ManyToOne thật
    // theo đúng yêu cầu nghiệp vụ: 1 user chỉ có ĐÚNG 1 role, 1 role có nhiều
    // user. Đặt tên roleEntity (không phải "role") để không đụng field
    // RoleEnum `role` đã có sẵn ở trên — 2 khái niệm khác nhau, cột DB khác
    // nhau ("role" vs "role_id"). Đã migrate dữ liệu cũ từ user_roles sang
    // cột role_id trước khi đổi field này (không mất dữ liệu — tại thời điểm
    // migrate, không user nào có >1 role nên chuyển 1-1 an toàn).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    private Role roleEntity;

    // 1 hotel có nhiều user (Manager/Staff/Reception/Owner), 1 user chỉ
    // thuộc đúng 1 hotel — khoá ngoại thật nằm ở đây (cột hotel_id trên
    // bảng users), KHÔNG còn ở Hotel nữa (trước đây Hotel.user là @OneToOne,
    // chỉ mô hình được 1-1, sai bản chất quan hệ 1-nhiều thật của nghiệp vụ).
    // null = không thuộc hotel nào cụ thể (Admin toàn hệ thống / khách hàng).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id")
    @JsonIgnore
    private Hotel hotel;

    @OneToMany(mappedBy = "user",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)

    private List<Discounts> discounts;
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

