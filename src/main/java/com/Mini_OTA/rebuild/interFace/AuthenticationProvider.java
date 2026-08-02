package com.Mini_OTA.rebuild.interFace;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.util.constant.AuthProvider;


public interface AuthenticationProvider {

    Object authenticate() throws ExceptMessage ;
    AuthProvider supports();
}
