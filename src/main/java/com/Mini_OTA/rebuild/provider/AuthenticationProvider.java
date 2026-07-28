package com.Mini_OTA.rebuild.provider;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.util.constant.AuthProvider;
import lombok.Getter;


public interface AuthenticationProvider {

    Object authenticate() throws ExceptMessage;
    AuthProvider supports();
}
