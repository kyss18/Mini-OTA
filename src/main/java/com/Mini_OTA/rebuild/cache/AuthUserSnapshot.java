package com.Mini_OTA.rebuild.cache;

public record AuthUserSnapshot(Long userId, Long roleId, boolean requirePasswordChange, int tokenVersion) {
}
