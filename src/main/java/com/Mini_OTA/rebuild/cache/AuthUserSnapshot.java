package com.Mini_OTA.rebuild.cache;

// Value of Redis key auth:user:{userId} — the per-user data the auth filters need on every request.
// tokenVersion will be added here once the column exists.
public record AuthUserSnapshot(Long userId, Long roleId, boolean requirePasswordChange) {
}
