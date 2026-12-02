package com.Mini_OTA.rebuild.domain.response.Role;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Item of GET /api/v1/admin/roles/options — the role dropdown on the admin
// user list. Only id + name, never the Role entity (permissions/users).
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResRoleOption {
    private Long id;
    private String name;
}
