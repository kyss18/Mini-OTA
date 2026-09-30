package com.Mini_OTA.rebuild.domain.response.Auth;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ResPasswordResetVerify {
    private boolean valid;
    private Instant expiresAt;
    private boolean requireOldPassword;
}
