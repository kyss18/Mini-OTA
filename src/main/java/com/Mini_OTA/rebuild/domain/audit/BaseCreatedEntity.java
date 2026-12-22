package com.Mini_OTA.rebuild.domain.audit;

import com.Mini_OTA.rebuild.util.JwtUtils;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;

import java.time.Instant;

// Audit cho entity chỉ cần biết "ai tạo, lúc nào" (UML/OOP/Audit.drawio, Page-1).
// Chỉ dùng JPA lifecycle callback — không @EnableJpaAuditing / AuditorAware.
// Cột để nullable ở mức DB: ddl-auto=update thêm cột NOT NULL vào bảng đã có
// dữ liệu sẽ lỗi trên MySQL; callback luôn gán giá trị cho bản ghi mới.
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

    // Lớp con override (vd. Room gán status mặc định) thì KHÔNG gắn lại
    // @PrePersist — Hibernate gọi method của lớp cha qua reflection, dispatch
    // ảo tới bản override nên chỉ chạy đúng 1 lần.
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
