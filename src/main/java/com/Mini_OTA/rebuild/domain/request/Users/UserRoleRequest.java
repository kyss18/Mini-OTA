package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

// Body cho POST /users/{userId}/roles — trước đây nhận Set<Long> roleIds
// (gán nhiều role cùng lúc, khớp ManyToMany cũ). Giờ User↔Role là ManyToOne
// thật (1 user chỉ 1 role), nên chỉ nhận đúng 1 roleId, thay thế role hiện
// tại (không cộng dồn).
@Getter
@Setter
public class UserRoleRequest {

    @NotNull(message = "Role ID is required")
    private Long roleId;
}
