package com.Mini_OTA.rebuild.cache;

// Value of Redis key auth:user:{userId} — the per-user data the auth filters need on every request:
// {"userId":1,"roleId":1,"requirePasswordChange":false,"tokenVersion":0}
// An old cached entry without "tokenVersion" is treated as a cache miss by AuthCacheService (reloaded
// from the DB), so it never silently becomes tokenVersion=0.
public record AuthUserSnapshot(Long userId, Long roleId, boolean requirePasswordChange, int tokenVersion) {
}
