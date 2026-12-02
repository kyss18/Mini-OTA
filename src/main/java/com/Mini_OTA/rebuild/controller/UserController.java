package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqCreateUserDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqForcedPasswordChangeDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqPasswordChangeDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqPasswordChangeRequirementDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateAllLocalDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateMeLocal;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateUserDTO;
import com.Mini_OTA.rebuild.domain.request.Users.UserSearchRequest;
import com.Mini_OTA.rebuild.domain.response.Auth.ResPasswordChangeSession;
import com.Mini_OTA.rebuild.domain.response.Role.ResRoleOption;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.domain.response.Users.ResUserPaginate;
import com.Mini_OTA.rebuild.service.PasswordResetService;
import com.Mini_OTA.rebuild.service.PermissionService;
import com.Mini_OTA.rebuild.service.RoleService;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import com.turkraft.springfilter.boot.Filter;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class UserController {
    private final UserService userService;
    private final PasswordResetService passwordResetService;
    private final PermissionService permissionService;
    private final RoleService roleService;
    public UserController(UserService userService, PasswordResetService passwordResetService, PermissionService permissionService, RoleService roleService) {
        this.userService = userService;
        this.passwordResetService = passwordResetService;
        this.permissionService = permissionService;
        this.roleService = roleService;
    }

    @PostMapping("/users")
    @ResponseBody
    @ApiMessage("Create user")
    public ResponseEntity<ResUser> users(@Valid  @RequestBody ReqCreateUserDTO reqCreateUserDTO) throws ExceptMessage {
        return ResponseEntity.ok(this.userService.create_user(reqCreateUserDTO));
    }
   
    @GetMapping("/users/me")
    @PreAuthorize("hasAuthority('USER_READ_OWN')")
    @ResponseBody
    @ApiMessage("Get my profile")
    public ResponseEntity<ResUser> getMe() throws ExceptMessage {
        Long id = JwtUtils.getIdUserLogin();
        return ResponseEntity.ok(this.userService.fetch_id(id));
    }

    // /api/v1/users/** is public in SecurityConfig, so isAuthenticated() is what
    // enforces the Bearer token here.
    @GetMapping("/users/me/permissions")
    @PreAuthorize("isAuthenticated()")
    @ResponseBody
    @ApiMessage("Get my permissions")
    public ResponseEntity<List<Permission>> getMyPermissions() {
        Long id = JwtUtils.getIdUserLogin();
        return ResponseEntity.ok(this.permissionService.getPermissionsByUser(id));
    }


    
    @GetMapping("/users")
    @PreAuthorize("hasAuthority('USER_READ')")
    @ResponseBody
    @ApiMessage("Users paginate")
    public  ResponseEntity<ResUserPaginate> users(@Filter Specification<User> specification, Pageable pageable) {
        return ResponseEntity.ok(userService.fetch_all(specification,pageable));
    }

//Update user
   
    @PutMapping("/users/me/local")
    @PreAuthorize("hasAuthority('USER_UPDATE_OWN')")
    @ResponseBody
    @ApiMessage("update my profile")
    public ResponseEntity<User> updateOwnUser(@Valid @RequestBody ReqUpdateMeLocal reqUpdateMeLocal) throws ExceptMessage, NotFound {
        return ResponseEntity.ok(this.userService.update_own(reqUpdateMeLocal));
    }

    @PutMapping("/users/me/oauth")
    @PreAuthorize("hasAuthority('USER_UPDATE_OWN')")
    @ResponseBody
    @ApiMessage("update a user")
    public ResponseEntity<ResUser> updateOauth(@Valid @RequestBody ReqUpdateUserDTO reqUpdateUserDTO) throws ExceptMessage {
        return ResponseEntity.ok(this.userService.update(reqUpdateUserDTO));
    }

    @PutMapping("/users/me/password")
    @PreAuthorize("hasAuthority('USER_UPDATE_OWN')")
    @ResponseBody
    @ApiMessage("update a user password")
    public ResponseEntity<ResUser> updatePassword(@Valid @RequestBody ReqUpdateUserDTO reqUpdateUserDTO) throws ExceptMessage {
        return ResponseEntity.ok(this.userService.update(reqUpdateUserDTO));
    }

    @PostMapping("/users/me/password-change-request")
    @PreAuthorize("hasAuthority('USER_UPDATE_OWN')")
    @ResponseBody
    @ApiMessage("Please check your email to change password")
    public ResponseEntity<Void> passwordChangeRequest() throws MessagingException {
        this.passwordResetService.requestPasswordChange();
        return ResponseEntity.ok().build();
    }

    // Admin-forced flow: the user (still logged in, blocked by PasswordChangeRequiredFilter) opens a
    // one-time session here. /api/v1/users/** is public, so isAuthenticated() enforces the Bearer token.
    @PostMapping("/users/me/password-change-session")
    @PreAuthorize("isAuthenticated()")
    @ResponseBody
    @ApiMessage("Password change session created")
    public ResponseEntity<ResPasswordChangeSession> passwordChangeSession() {
        return ResponseEntity.ok(this.passwordResetService.createForcedChangeSession());
    }

    // Authenticated by the reset token from the email link, not a Bearer token
    // (/api/v1/users/** is in SecurityConfig.PUBLIC_ENDPOINTS).
    @PostMapping("/users/me/password-change")
    @ResponseBody
    @ApiMessage("Password changed successfully")
    public ResponseEntity<Void> passwordChange(@Valid @RequestBody ReqPasswordChangeDTO req) throws ExceptMessage, MessagingException {
        this.passwordResetService.changePassword(req);
        return ResponseEntity.ok().build();
    }

    // Admin-forced change, authenticated by the one-time sessionId from /users/me/password-change-session.
    @PostMapping("/users/me/password-change-forced")
    @ResponseBody
    @ApiMessage("Password changed successfully")
    public ResponseEntity<Void> passwordChangeForced(@Valid @RequestBody ReqForcedPasswordChangeDTO req) throws ExceptMessage, MessagingException {
        this.passwordResetService.changeForcedPassword(req);
        return ResponseEntity.ok().build();
    }

    //Admin
    // force selected users to change their password
    @PostMapping("/users/password-change-requirement")
    @PreAuthorize("hasAuthority('USER_UPDATE_ALL')")
    @ResponseBody
    @ApiMessage("Users are required to change their password")
    public ResponseEntity<Void> requirePasswordChange(@Valid @RequestBody ReqPasswordChangeRequirementDTO req) throws NotFound {
        this.userService.require_password_change(req);
        return ResponseEntity.ok().build();
    }
    // reset password user
    @PutMapping("/admin/users/{userId}/password")
    @PreAuthorize("hasAuthority('USER_UPDATE_ALL')")
    @ResponseBody
    @ApiMessage("reset user password")
    public User resetPassword(@PathVariable Long userId, @Valid @RequestBody ReqUpdateUserDTO req) {
        return null;
    }
    //update Admin
    @PutMapping("/admin/users/{userId}")
    @PreAuthorize("hasAuthority('USER_UPDATE_ALL')")
    @ResponseBody
    @ApiMessage("update a user by admin")
    public ResponseEntity<ResUser> updateAll(@PathVariable Long userId, @Valid @RequestBody ReqUpdateAllLocalDTO req) throws NotFound, ExceptMessage {
        return ResponseEntity.ok(this.userService.update_All(userId, req));
    }
    //get all user
    @GetMapping("/admin/users")
    @PreAuthorize("hasAuthority('USER_READ_ALL')")
    @ResponseBody
    @ApiMessage("get all user")
    public ResponseEntity<ResUserPaginate> searchUsers(@ModelAttribute UserSearchRequest req, Pageable pageable) {
        return ResponseEntity.ok(userService.searchUsers(req, pageable));
    }

    // Distinct email domains for the admin filter dropdown.
    @GetMapping("/admin/users/email-domains")
    @PreAuthorize("hasAuthority('USER_READ_ALL')")
    @ResponseBody
    @ApiMessage("get all email domains")
    public ResponseEntity<List<String>> getEmailDomains() {
        return ResponseEntity.ok(this.userService.getEmailDomains());
    }

    @GetMapping("/admin/users/{userId}")
    @PreAuthorize("hasAuthority('USER_READ_ALL')")
    @ResponseBody
    @ApiMessage("get user by id")
    public ResponseEntity<User> getById(@PathVariable Long userId) throws ExceptMessage {

        return ResponseEntity.ok( this.userService.fetch_id_all(userId));
    }

    @DeleteMapping("/admin/users/{id}")
    @PreAuthorize("hasAuthority('USER_DELETE')")
    @ResponseBody
    @ApiMessage("Delete user by id")
    public ResponseEntity<Void> delete(@PathVariable Long id) throws ExceptMessage {
        this.userService.delete(id);
        return ResponseEntity.ok().build();
    }

    // Role dropdown for the admin user list filter (id + name only).
    @GetMapping("/admin/roles/options")
    @PreAuthorize("hasAuthority('USER_READ_ALL')")
    @ResponseBody
    @ApiMessage("get role options")
    public ResponseEntity<List<ResRoleOption>> getRoleOptions() {
        return ResponseEntity.ok(roleService.getRoleOptions());
    }
}
