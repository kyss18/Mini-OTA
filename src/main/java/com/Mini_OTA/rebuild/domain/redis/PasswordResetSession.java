package com.Mini_OTA.rebuild.domain.redis;

import com.Mini_OTA.rebuild.util.constant.PasswordResetPurpose;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PasswordResetSession {
    private Long userId;
    private Instant expiresAt;
    private PasswordResetPurpose purpose;
}
