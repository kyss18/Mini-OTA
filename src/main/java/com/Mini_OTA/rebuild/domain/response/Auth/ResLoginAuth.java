package com.Mini_OTA.rebuild.domain.response.Auth;

import com.Mini_OTA.rebuild.util.constant.StatusAccount;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Setter
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResLoginAuth {
    private ResSession session;
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ResSession {
        private StatusAccount status;
        private String accessToken;
        private String sessionId;
        private Instant sessionExpiredAt;
        private String email;
        private String name;

    }
}
