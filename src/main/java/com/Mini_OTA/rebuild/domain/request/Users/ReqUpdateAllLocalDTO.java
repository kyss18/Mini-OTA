package com.Mini_OTA.rebuild.domain.request.Users;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class ReqUpdateAllLocalDTO {
    private String email;
    private String password;
    private String phone;
    private String fullName;
    private String username;
    private Long hotelId;
    private Long roleId;
}
