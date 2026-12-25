package com.Mini_OTA.rebuild.domain.audit;

import com.Mini_OTA.rebuild.util.JwtUtils;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;

import java.time.Instant;

@MappedSuperclass
public abstract class BaseCreatedEntity {

    public static final String SYSTEM_ACTOR = "SYSTEM";

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "created_by", updatable = false)
    private String createdBy;

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
        this.createdBy = currentActor();
    }

    protected static String currentActor() {
        return JwtUtils.getCurrentUserLogin()
                .filter(s -> !s.isBlank())
                .orElse(SYSTEM_ACTOR);
    }
}
