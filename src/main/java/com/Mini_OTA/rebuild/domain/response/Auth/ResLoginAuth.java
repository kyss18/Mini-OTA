package com.Mini_OTA.rebuild.domain.response.Auth;

import com.Mini_OTA.rebuild.util.constant.StatusAccount;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResLoginAuth {
    private StatusAccount status;
    private String accessToken;
    private String sessionId;
    private String email;
    private String name;
}
