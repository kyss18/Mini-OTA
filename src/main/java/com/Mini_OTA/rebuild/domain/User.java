package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AccessLevel;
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
    @JsonIgnore
    private String password;
    private String phone;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss",timezone = "America/Los_Angeles")
    private Instant createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss",timezone = "UTC")
    private Instant updatedAt;

    @Column(columnDefinition = "MEDIUMTEXT")
    @JsonIgnore
    private String refreshToken;

    // Stripe Customer id (cus_...) — tạo lần đầu user thanh toán, tái dùng cho các lần sau.
    @JsonIgnore
    @Column(name = "stripe_customer_id", unique = true)
    private String stripeCustomerId;

    private String createdBy;

    private String updatedBy;
    private Boolean isRegister=false;

    // Set by an admin (UserService.require_password_change); PasswordChangeRequiredFilter blocks
    // every protected API until the user completes the forced password change.
    // Boxed so a legacy NULL row (before JwtVersion.sql ran) still loads; read it via
    // isRequirePasswordChange(), which treats NULL as false.
    @Column(nullable = false, columnDefinition = "boolean default false")
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private Boolean requirePasswordChange = false;

    // JWT revocation: copied into every access/refresh token as the "tokenVersion" claim.
    // Bumped (+1) on password change, forced change, logout, role/hotel change, role permission edit;
    // a token whose claim differs from this value is rejected (PasswordChangeRequiredFilter, /auth/refresh).
    @JsonIgnore
    @Column(name = "token_version", nullable = false, columnDefinition = "int default 0")
    private int tokenVersion = 0;

    @OneToMany(mappedBy = "user",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)

    private List<Wishlist> wishlist;

    @OneToMany(mappedBy = "user",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Booking> bookings;

    @OneToMany(mappedBy = "user",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Review> reviews;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    private Role roleEntity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id")
    @JsonIgnore
    private Hotel hotel;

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

    public boolean isRequirePasswordChange() {
        return Boolean.TRUE.equals(requirePasswordChange);
    }

    public void setRequirePasswordChange(boolean requirePasswordChange) {
        this.requirePasswordChange = requirePasswordChange;
    }

    public void incrementTokenVersion() {
        this.tokenVersion++;
    }

    // Admin is decided by the real Role (role_id), not by a separate column.
    @JsonIgnore
    public boolean isAdmin() {
        return roleEntity != null && "ROLE_ADMIN".equals(roleEntity.getRoleName());
    }
}

