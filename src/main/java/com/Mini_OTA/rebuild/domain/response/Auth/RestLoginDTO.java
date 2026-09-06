package com.Mini_OTA.rebuild.domain.response.Auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RestLoginDTO {
    private String access_token;
    private UserLogin user;

    @Getter
    @Setter
    static public class UserLogin {
        private Long id;
        private String email;
        private String name;
        // 0 = admin toàn hệ thống, != 0 = owner/staff của hotel đó, null =
        // customer. Không dùng @AllArgsConstructor nữa vì thêm field này sẽ
        // phá hết các chỗ đang gọi constructor 3 tham số cũ (refresh-token,
        // Google login...) — giữ constructor 3 tham số cũ, set hotelId riêng
        // qua setter (có sẵn từ @Setter) ở chỗ thật sự cần (AuthController.login).
        private Long hotelId;

        public UserLogin(Long id, String email, String name) {
            this.id = id;
            this.email = email;
            this.name = name;
        }
    }
}
