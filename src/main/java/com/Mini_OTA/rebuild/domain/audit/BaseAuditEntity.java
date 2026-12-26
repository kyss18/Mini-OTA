package com.Mini_OTA.rebuild.domain.audit;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PreUpdate;

import java.time.Instant;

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

    public void touch() {
        this.updatedAt = Instant.now();
        this.updatedBy = currentActor();
    }
}
