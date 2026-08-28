package com.Mini_OTA.rebuild.controller.Users;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqCreateUserDTO;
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
    // Cùng lý do nới ở PUT /users bên dưới: khách thường cần đọc lại hồ sơ của
    // CHÍNH MÌNH để đổ dữ liệu lên form sửa hồ sơ (trang /account), nhưng
    // không có quyền USER_READ (quyền admin). Check self-or-permission ở ĐÂY
    // (controller), KHÔNG đặt trong UserService.fetch_id, vì fetch_id có
    // @Cacheable theo id — nếu check nằm trong đó, lần gọi thứ 2 trở đi cho
    // cùng id sẽ ăn cache và bỏ qua luôn việc kiểm tra quyền (lỗ hổng: user A
    // đọc được hồ sơ cache sẵn của user B).
    @GetMapping("/users/{id}")
    @PreAuthorize("isAuthenticated()")
    @ResponseBody
    @ApiMessage("Get user by id")
    public ResponseEntity<ResUser> users(@PathVariable Long id) throws ExceptMessage {
        boolean isSelf = id.equals(JwtUtils.getIdUserLogin());
        boolean hasReadAuthority = SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().anyMatch(a -> a.getAuthority().equals("USER_READ"));
        if (!isSelf && !hasReadAuthority) {
            throw new Forbidden("Bạn không có quyền xem hồ sơ người dùng này");
        }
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

    // Trước đây yêu cầu cứng quyền USER_UPDATE (chỉ admin) — nghĩa là khách tự
    // đăng ký (không có Role nào) không thể tự sửa hồ sơ của chính mình. Giờ
    // chỉ cần đăng nhập; UserService.update tự phân biệt "tự sửa hồ sơ mình"
    // (không được đổi field role, tránh tự nâng quyền) với "admin có
    // USER_UPDATE sửa user khác" (được đổi mọi field, giữ hành vi cũ).
    @PutMapping("/users")
    @PreAuthorize("isAuthenticated()")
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
