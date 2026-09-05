package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Bug thật đã xác nhận: @Builder một mình che mất constructor không tham số
// mặc định của Lombok — Jackson (deserialize JSON -> object cho @RequestBody)
// cần constructor không tham số + setter, thiếu nó thì lỗi 500
// "Type definition error" ngay khi gọi PUT /users/me/local, dù curl gửi
// JSON hợp lệ. Thêm @NoArgsConstructor (Jackson dùng) + @AllArgsConstructor
// (để @Builder vẫn hoạt động như cũ, không phá code nào đang dùng .builder()).
@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class ReqUpdateMeLocal {

    private String fullName;
    private String username;
    private String email;
    private String phone;
    @NotBlank(message = "Password is required")
    private String password;

}
