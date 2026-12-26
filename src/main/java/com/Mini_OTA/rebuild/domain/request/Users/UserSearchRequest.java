package com.Mini_OTA.rebuild.domain.request.Users;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserSearchRequest {
    private String emailName;
    private String emailDomain;
    private Long roleId;
}
