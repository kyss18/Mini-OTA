package com.Mini_OTA.rebuild.domain.response.Auth;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResLoginSession {
    private String email;
    private String name;
    private String sessionId;
}
