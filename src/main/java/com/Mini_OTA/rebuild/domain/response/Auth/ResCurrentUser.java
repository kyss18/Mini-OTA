package com.Mini_OTA.rebuild.domain.response.Auth;

import com.Mini_OTA.rebuild.domain.Role;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResCurrentUser {
    private Long id;
    private String email;
    private String name;
    private Long hotelId;
    private Role role;
}
