package com.Mini_OTA.rebuild.controller.dev;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.request.Users.ReqCreateOwnerDTO;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.service.dev.UserDevService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Dev-only, public ("/api/v1/dev/**" is in SecurityConfig.PUBLIC_ENDPOINTS).
@RestController
@Profile("dev")
@RequestMapping("/api/v1/dev")
public class UserDevController {
    private final UserDevService userDevService;

    public UserDevController(UserDevService userDevService) {
        this.userDevService = userDevService;
    }

    // Create an owner account only (ROLE_OWNER, no hotel yet).
    @PostMapping("/users/owner")
    @ApiMessage("Create owner account")
    public ResponseEntity<ResUser> createOwner(@Valid @RequestBody ReqCreateOwnerDTO req) throws ExceptMessage {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.userDevService.createOwner(req));
    }
}
