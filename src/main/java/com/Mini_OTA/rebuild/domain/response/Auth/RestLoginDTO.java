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
        private Long hotelId;

        public UserLogin(Long id, String email, String name) {
            this.id = id;
            this.email = email;
            this.name = name;
        }
    }
}
