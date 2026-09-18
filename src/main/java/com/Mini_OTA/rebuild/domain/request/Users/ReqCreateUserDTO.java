package com.Mini_OTA.rebuild.domain.request.Users;

import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import jakarta.persistence.Column;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReqCreateUserDTO {
    @NotBlank(message = "Full Name is required")
    private String fullName;
    @NotBlank(message = "Username is required")
    private String username;
    @NotBlank(message = "Email is required")
    @Email(regexp = "[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,3}",message = "Email incorrect")
    private String email;
    @NotBlank(message = "Password is required")
    private String password;
    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Phone number is invalid")
    private String phone;
    private RoleEnum role;
    // null = không gán khách sạn (customer, mặc định). 0 (hotel "Hệ thống",
    // sentinel admin toàn hệ thống — xem StartupRunner.seedSystemHotel()) bị
    // UserService.create_user() chặn tường minh, không cho gán qua API tạo
    // user thường — hotelId=0 chỉ dành cho tài khoản admin gốc do seed sinh
    // ra, không phải thứ tạo tuỳ ý qua form được.
    private Long hotelId;
}
