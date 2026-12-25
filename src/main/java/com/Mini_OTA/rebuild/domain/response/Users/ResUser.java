package com.Mini_OTA.rebuild.domain.response.Users;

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
        private Long roleId;
        private String roleName;
        private Long hotelId;
        private Instant createdAt;
        private Instant updatedAt;
        private String createdBy;
        private String updatedBy;
}
