package com.Mini_OTA.rebuild.domain.request.Users;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Body for PUT /admin/users/{userId} (UserService.update_All) — an
// admin/staff with USER_UPDATE_ALL editing another user's profile. All
// fields are optional/partial-update: null or blank means "leave this field
// as-is", same convention as ReqUpdateMeLocal. The target user's id comes
// from the path variable, not from this body.
@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class ReqUpdateAllLocalDTO {
    private String email;
    // Plain text here — UserService.update_All hashes it before saving,
    // never stores/compares it as-is.
    private String password;
    private String phone;
    private String fullName;
    private String username;
    // Cùng quy ước "null = giữ nguyên" như các field String ở trên (không
    // dùng để BỎ gán hotel khỏi 1 user đã có — chưa hỗ trợ, giống việc các
    // field String khác cũng không có cách "xoá về rỗng" qua endpoint này).
    // 0 (hotel "Hệ thống") bị UserService.update_All() chặn tường minh, cùng
    // lý do như ReqCreateUserDTO.hotelId.
    private Long hotelId;
    // Gộp từ endpoint POST /users/{userId}/roles cũ (đã xoá) — 1 request duy
    // nhất sửa hết profile lẫn role, không còn 2 lời gọi API tách rời cho
    // cùng 1 hành động "admin sửa user khác" nữa. Cùng quy ước null = giữ
    // nguyên. UserService.update_All() chặn không cho gán role có level <=
    // level của người gọi (không tự tạo ra người ngang/mạnh hơn mình) — bảo
    // mật thật kế thừa từ RoleService, endpoint addRole cũ KHÔNG hề có check
    // này.
    private Long roleId;
}
