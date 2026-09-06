package com.Mini_OTA.rebuild.domain.response.Auth;

import com.Mini_OTA.rebuild.domain.Role;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

// GET /auth/me — danh tính + quyền THẬT (Role/Permission) của chính người
// đang đăng nhập, để frontend ẩn/hiện UI theo đúng quyền thay vì đoán/fail-
// open. Trả thẳng Set<Role> (đã có sẵn @JsonIgnore đúng chỗ ở Role.users/
// Permission.roles) thay vì tạo DTO Role/Permission riêng — tránh trùng lặp
// không cần thiết.
@Getter
@Setter
public class ResCurrentUser {
    private Long id;
    private String email;
    private String name;
    // 0 = admin toàn hệ thống, != 0 = owner/staff của hotel đó, null = customer.
    private Long hotelId;
    private Set<Role> roles;
}
