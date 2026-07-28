package com.Mini_OTA.rebuild.controller.Auth;

import com.Mini_OTA.rebuild.domain.request.LoginDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.ResPrincipal;
import com.Mini_OTA.rebuild.domain.response.Auth.RestLoginDTO;
import com.Mini_OTA.rebuild.service.AuthService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final JwtUtils jwtUtils;
    private final AuthenticationManager authenticationManager;
    public AuthController(AuthService authService, JwtUtils jwtUtils, AuthenticationManager authenticationManager) {
        this.authService = authService;
        this.jwtUtils = jwtUtils;
        this.authenticationManager = authenticationManager;
    }
    @RequestMapping("/login")
    @ResponseBody
    public ResponseEntity<RestLoginDTO> login(@Valid @RequestBody LoginDTO loginDTO){
        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                loginDTO.getEmail(), loginDTO.getPassword());
        Authentication authentication = authenticationManager.authenticate(authenticationToken);

        com.Mini_OTA.rebuild.domain.response.Auth.ResPrincipal resPrincipal = this.jwtUtils.getPrincipal(authentication);
        RestLoginDTO.UserLogin userLogin= new RestLoginDTO.UserLogin(resPrincipal.getId(),resPrincipal.getEmail(),resPrincipal.getName());
        RestLoginDTO restLoginDTO = new RestLoginDTO();
        String access_token=this.jwtUtils.createAccessToken(authentication);
        restLoginDTO.setUser(userLogin);
        restLoginDTO.setAccess_token(access_token);
        return ResponseEntity.ok(restLoginDTO);
    }
}
