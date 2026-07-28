package com.Mini_OTA.rebuild.controller.Auth;

import com.Mini_OTA.rebuild.domain.request.LoginDTO;
import com.Mini_OTA.rebuild.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    public AuthController(AuthService authService) {
        this.authService = authService;
    }
    @RequestMapping("/login")
    @ResponseBody
    public ResponseEntity<String> login(@Valid @RequestBody LoginDTO loginDTO){
        Boolean isValid=this.authService.validateUser(loginDTO);

        return ResponseEntity.ok(isValid ? "Login success" : "Login failed");
    }
}
