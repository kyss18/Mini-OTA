package com.Mini_OTA.rebuild.provider;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.util.constant.AuthProvider;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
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

        } catch (HttpServerErrorException.InternalServerError e) {

            throw new ExceptMessage("Invalid Google ID Token");

        }

    }

    @Override
    public AuthProvider supports() {
        return AuthProvider.GOOGLE;
    }
}
