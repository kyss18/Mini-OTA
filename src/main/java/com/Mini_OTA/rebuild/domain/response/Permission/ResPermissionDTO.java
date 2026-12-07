package com.Mini_OTA.rebuild.domain.response.Permission;

// Immutable, cache-safe view of a Permission (never cache the JPA entity).
public record ResPermissionDTO(Long id, String permissionName, String module) {
}
