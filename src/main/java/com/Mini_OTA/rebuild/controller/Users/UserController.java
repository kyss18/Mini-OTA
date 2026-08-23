package com.Mini_OTA.rebuild.controller.Users;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqCreateUserDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateUserDTO;
import com.Mini_OTA.rebuild.domain.request.Users.UserRoleRequest;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.domain.response.Users.ResUserPagniate;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.turkraft.springfilter.boot.Filter;

@RestController
@RequestMapping("/api/v1")
public class UserController {
    private final UserService userService;
    public UserController(UserService userService) {
        this.userService = userService;
    }
    @PostMapping("/users")
    @ResponseBody
    @ApiMessage("Create user")
    public ResponseEntity<ResUser> users(@Valid  @RequestBody ReqCreateUserDTO reqCreateUserDTO) throws ExceptMessage {
        return ResponseEntity.ok(this.userService.create_user(reqCreateUserDTO));
    }
    @GetMapping("/users/{id}")
    @PreAuthorize("hasAuthority('USER_READ')")
    @ResponseBody
    @ApiMessage("Get user by id")
    public ResponseEntity<ResUser> users(@PathVariable Long id) throws ExceptMessage {
        return ResponseEntity.ok(this.userService.fetch_id(id));
    }
    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasAuthority('USER_DELETE')")
    @ResponseBody
    @ApiMessage("Delete user by id")
    public ResponseEntity<Void> delete(@PathVariable Long id) throws ExceptMessage {
        this.userService.delete(id);
        return ResponseEntity.ok().build();
    }
    @GetMapping("/users")
    @PreAuthorize("hasAuthority('USER_READ')")
    @ResponseBody
    @ApiMessage("Users paginate")
    public  ResponseEntity<ResUserPagniate> users(@Filter Specification<User> specification, Pageable pageable) {
        return ResponseEntity.ok(userService.fetch_all(specification,pageable));
    }

    @PutMapping("/users")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    @ResponseBody
    @ApiMessage("update a user")
    public ResponseEntity<ResUser> update(@RequestBody ReqUpdateUserDTO reqUpdateUserDTO) throws ExceptMessage {
        return ResponseEntity.ok(this.userService.update(reqUpdateUserDTO));
    }
    @PostMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    @ResponseBody
    @ApiMessage("add role for user")
    public ResponseEntity<User> addRole(@Valid @PathVariable Long userId,
                                        @RequestBody UserRoleRequest userRoleRequest) throws Exception {
        return ResponseEntity.ok(this.userService.addroles(userId,userRoleRequest));
    }
}
