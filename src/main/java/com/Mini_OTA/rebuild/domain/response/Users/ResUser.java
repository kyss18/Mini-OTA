package com.Mini_OTA.rebuild.domain.response.Users;

import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.Instant;

@Getter
@Setter
public class ResUser {
        private Long id;
        private String email;
        private String fullName;
        private String username;
        private String phone;
        private RoleEnum role;
        // 0 = admin toàn hệ thống, != 0 = owner/staff của hotel đó, null = customer.
        private Long hotelId;
        private Instant createdAt;
        private Instant updatedAt;
        private String createdBy;
        private String updatedBy;
}
