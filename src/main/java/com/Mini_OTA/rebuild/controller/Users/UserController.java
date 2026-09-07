package com.Mini_OTA.rebuild.controller.Users;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqCreateUserDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateAllLocalDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateMeLocal;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateUserDTO;
import com.Mini_OTA.rebuild.domain.request.Users.UserRoleRequest;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.domain.response.Users.ResUserPagniate;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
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
    // Get me — id lấy thẳng từ JWT của người gọi, không nhận id từ request
    // (trước đây có @PathVariable Long id nhưng path "/users/me" không có
    // {id} nào cả — Long id luôn null, chưa từng chạy đúng, bug thật vừa
    // sửa). Đã tự chỉ đọc hồ sơ CHÍNH MÌNH nên không cần check quyền
    // USER_READ nữa — chỉ cần đăng nhập (USER_READ_OWN) là đủ.
    @GetMapping("/users/me")
    @PreAuthorize("hasAuthority('USER_READ_OWN')")
    @ResponseBody
    @ApiMessage("Get my profile")
    public ResponseEntity<ResUser> getMe() throws ExceptMessage {
        Long id = JwtUtils.getIdUserLogin();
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
//Update user
    // Trước đây gọi nhầm userService.update(ReqUpdateUserDTO) — method dùng
    // cho admin sửa user khác (bắt buộc id, không xác thực lại password) —
    // đổi đúng sang update_own(ReqUpdateMeLocal): id tự lấy từ JWT (không
    // nhận id từ client), bắt buộc gửi đúng password HIỆN TẠI để xác thực
    // lại trước khi cho sửa, field nào để trống thì giữ nguyên.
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

    //Admin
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
    public ResponseEntity<ResUserPagniate> getUserAllPermission(Pageable pageable) throws NotFound {
        return ResponseEntity.ok(userService.fetch_all_permission(pageable));
    }
    //get user by id
    // Bật lại — bị comment ra để lại lỗ hổng thật: bất kỳ ai đăng nhập (kể cả
    // customer thường) cũng xem được hồ sơ đầy đủ (email/phone/roles) của
    // BẤT KỲ user nào chỉ bằng cách đổi userId trên URL.
    @GetMapping("/admin/users/{userId}")
    @PreAuthorize("hasAuthority('USER_READ_ALL')")
    @ResponseBody
    @ApiMessage("get user by id")
    public ResponseEntity<User> getById(@PathVariable Long userId) throws ExceptMessage {

        return ResponseEntity.ok( this.userService.fetch_id_all(userId));
    }
    // Bật lại — bị comment ra để lại lỗ hổng NGHIÊM TRỌNG: bất kỳ ai đăng
    // nhập (kể cả customer thường) cũng gán được BẤT KỲ role nào (kể cả
    // ROLE_ADMIN) cho BẤT KỲ user nào, kể cả tự gán cho chính mình — tự nâng
    // quyền lên admin toàn hệ thống chỉ bằng 1 request.
    //
    // Bug thật vừa vấp: quyền yêu cầu ở đây là "USER_UPDATE" — permission NÀY
    // KHÔNG TỒN TẠI trong catalog thật (chỉ có USER_UPDATE_OWN/USER_UPDATE_ALL,
    // xem StartupRunner.seedPermissions), nên @PreAuthorize này KHÔNG BAO GIỜ
    // pass được, kể cả với admin@gmail.com (ROLE_ADMIN có union TOÀN BỘ
    // permission thật đang tồn tại, nhưng "USER_UPDATE" không tồn tại thì
    // không có gì để union vào) — admin tổng toàn quyền vẫn bị 403 khi gán
    // role cho user. Đổi sang đúng tên permission thật đang dùng cho các thao
    // tác "admin sửa user khác" khác (khớp PUT /admin/users/{userId}).
    @PostMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('USER_UPDATE_ALL')")
    @ResponseBody
    @ApiMessage("add role for user")
    public ResponseEntity<User> addRole(@Valid @PathVariable Long userId,
                                        @RequestBody UserRoleRequest userRoleRequest) throws Exception {
        return ResponseEntity.ok(this.userService.addroles(userId,userRoleRequest));
    }
}
