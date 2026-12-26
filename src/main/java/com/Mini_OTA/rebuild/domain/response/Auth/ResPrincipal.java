package com.Mini_OTA.rebuild.domain.response.Auth;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class ResPrincipal {
    private Long id;
    private String email;
    private String name;
    private Long hotelId;
}
