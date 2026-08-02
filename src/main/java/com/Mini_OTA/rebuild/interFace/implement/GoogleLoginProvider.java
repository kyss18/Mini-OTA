package com.Mini_OTA.rebuild.interFace.implement;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.interFace.AuthenticationProvider;
import com.Mini_OTA.rebuild.util.constant.AuthProvider;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.client.RestClient;

import java.util.Map;
@Getter
@Setter
public class GoogleLoginProvider implements AuthenticationProvider {
    private final String credential;
    public GoogleLoginProvider(String credential) {
        this.credential = credential;
    }
    @Override
    public Object authenticate() throws ExceptMessage {
        RestClient restClient = RestClient.create();
        try {

            Map<String, Object> payload = restClient.get()

                    .uri("https://oauth2.googleapis.com/tokeninfo?id_token={token}", credential)

                    .retrieve()

                    .body(Map.class);
            return payload;
            // Token hợp lệ

        } catch (Exception e) {
            throw new ExceptMessage("Invalid token");
        }
    }

    @Override
    public AuthProvider supports() {
        return AuthProvider.GOOGLE;
    }
}
