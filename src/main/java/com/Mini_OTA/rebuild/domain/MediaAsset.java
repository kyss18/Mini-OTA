package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.MediaKind;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

// Bảng ảnh DÙNG CHUNG cho cả Hotel lẫn Room — KHÔNG có khoá ngoại tới
// hotels/rooms (chỉ lưu ownerType + ownerId dạng số thô), nên module media
// này không phụ thuộc ngược vào domain Hotel/Room, đúng yêu cầu "module
// riêng, độc lập". Việc "ownerId này có thật và người gọi có quyền sửa
// không" do MediaService tự tra HotelRepository/RoomRepository khi cần, chứ
// không qua JPA relation ở entity này.
@Entity
@Table(name = "media_assets")
@Getter
@Setter
public class MediaAsset {
    // id = UUID do MediaService sinh lúc presign (dùng luôn làm tên file
    // trên R2) — assigned identifier, không @GeneratedValue, cùng kiểu với
    // Province/Ward.id trong dự án này.
    @Id
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MediaOwnerType ownerType;

    @Column(nullable = false)
    private Long ownerId;

    // THUMBNAIL (1 ảnh, thay thế khi upload mới) hay PANORAMA (nhiều ảnh,
    // chỉ ROOM) — xem MediaKind.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MediaKind kind;

    // Đường dẫn object thật trên R2, vd. hotels/3/rooms/12/panorama/<uuid>.jpg.
    @Column(nullable = false, unique = true)
    private String objectKey;

    // URL public để FE hiển thị thẳng (r2.public-base-url + "/" + objectKey).
    @Column(nullable = false)
    private String url;

    private int sortOrder;

    private String createdBy;
    private Instant createdAt;
    private String updatedBy;
    private Instant updatedAt;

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
