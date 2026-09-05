package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Table(name="reviews")
@Data
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Integer rating;
    private String comment;
    private Instant createdAt;

    // Review giờ đọc công khai (không cần đăng nhập) — @JsonIgnore riêng
    // password/refreshToken ở User đã chặn rò rỉ nghiêm trọng nhất, nhưng
    // response review vẫn không nên phơi hết email/sđt/roles/quyền của người
    // viết ra cho khách vãng lai xem. Chỉ ẩn PHẦN NHẠY CẢM khi serialize qua
    // đường Review.user — nơi khác đọc User trực tiếp (vd. trang quản lý
    // user của admin) không bị ảnh hưởng.
    @JsonIgnoreProperties({"email", "phone", "role", "roles", "createdBy", "updatedBy", "discounts", "hotel", "wishlist"})
    @ManyToOne
    @JoinColumn(name = "user_id",nullable = false)

    private User user;
    @ManyToOne
    @JoinColumn(name = "room_id")

    private Room room;
    @ManyToOne
    @JoinColumn(name = "hotel_id")

    private Hotel hotel;


    @PrePersist
    public void prePersist(){
        this.createdAt = Instant.now();
    }
}
