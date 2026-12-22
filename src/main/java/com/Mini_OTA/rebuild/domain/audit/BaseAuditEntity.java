package com.Mini_OTA.rebuild.domain.audit;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PreUpdate;

import java.time.Instant;

// Audit đầy đủ: tạo + sửa lần cuối (UML/OOP/Audit.drawio, Page-1).
@MappedSuperclass
public abstract class BaseAuditEntity extends BaseCreatedEntity {

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "updated_by")
    private String updatedBy;

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    // Không gắn @PrePersist: được gọi qua callback của BaseCreatedEntity.
    @Override
    protected void onCreate() {
        super.onCreate();
        this.updatedAt = getCreatedAt();
        this.updatedBy = getCreatedBy();
    }

    @PreUpdate
    protected void onUpdate() {
        touch();
    }

    // Bump updatedAt/updatedBy thủ công cho trường hợp @PreUpdate không chạy,
    // vd. chỉ đổi collection @ManyToMany (entity không "dirty").
    public void touch() {
        this.updatedAt = Instant.now();
        this.updatedBy = currentActor();
    }
}
