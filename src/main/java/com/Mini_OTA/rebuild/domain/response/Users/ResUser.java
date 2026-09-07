package com.Mini_OTA.rebuild.domain.response.Users;

import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.Instant;

@Getter
@Setter
public class ResUser {
        private Long id;
        private String email;
        private String fullName;
        private String username;
        private String phone;
        private RoleEnum role;
        // Role THẬT (khác hẳn field "role" ở trên — chỉ là RoleEnum cosmetic,
        // không cấp quyền gì, xem User.roleEntity). Trả phẳng id+tên thay vì
        // nguyên object Role (tránh kéo theo Permission lồng bên trong, dễ
        // dính LazyInitializationException/response phình to không cần
        // thiết) — đủ để trang Quản lý user hiển thị cột "Vai trò" và
        // dropdown gán role preselect đúng giá trị hiện tại.
        private Long roleId;
        private String roleName;
        // 0 = admin toàn hệ thống, != 0 = owner/staff của hotel đó, null = customer.
        private Long hotelId;
        private Instant createdAt;
        private Instant updatedAt;
        private String createdBy;
        private String updatedBy;
}
