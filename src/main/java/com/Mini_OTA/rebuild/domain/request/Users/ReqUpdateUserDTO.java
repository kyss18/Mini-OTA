package com.Mini_OTA.rebuild.domain.request.Users;

import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import jakarta.persistence.Column;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReqUpdateUserDTO {
    @NotNull(message = "Id is required")
    private Long id;
    @NotBlank(message = "Full Name is required")
    private String fullName;
    @NotBlank(message = "Username is required")
    private String username;
    @NotBlank(message = "Email is required")
    @Email(regexp = "[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,3}",message = "Email incorrect")
    @Column(unique=true)
    private String email;
    // Không @NotBlank nữa — để trống nghĩa là GIỮ NGUYÊN mật khẩu cũ (xem
    // UserService.update). Trước đây field này bắt buộc và bị ghi thẳng
    // không hash lại (bug thật, đã sửa), buộc FE phải luôn bắt nhập lại
    // password ở mọi lần sửa hồ sơ — không còn cần thiết nữa.
    private String password;
    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Phone number is invalid")
    private String phone;
    private RoleEnum role;
}
