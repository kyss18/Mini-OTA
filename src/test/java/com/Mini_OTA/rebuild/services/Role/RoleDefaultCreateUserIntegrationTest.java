package com.Mini_OTA.rebuild.services.Role;

import com.Mini_OTA.rebuild.component.StartupRunner;
import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqGuestVerifyOtpDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqCreateUserDTO;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.service.GuestOtpService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// setDefalutRole_test.md — "Create user" table.
@Tag("mysql")
public class RoleDefaultCreateUserIntegrationTest extends RoleDefaultFixture {

    @Autowired
    private GuestOtpService guestOtpService;
    @Autowired
    private StartupRunner startupRunner;

    private ReqCreateUserDTO signup(String email) {
        ReqCreateUserDTO req = new ReqCreateUserDTO();
        req.setEmail(email);
        req.setFullName("Signup User");
        req.setUsername("rdt_" + tag + "_su");
        req.setPassword("123456");
        req.setPhone("0900000001");
        return req;
    }

    private ReqGuestVerifyOtpDTO guest(String email) {
        ReqGuestVerifyOtpDTO req = new ReqGuestVerifyOtpDTO();
        req.setEmail(email);
        req.setFullName("Guest User");
        req.setPhone("0900000002");
        req.setOtp("000000");
        return req;
    }

    private User socialSignupEntity(String email) {
        User u = new User();
        u.setEmail(email);
        u.setFullName("Social User");
        // A role already on the entity must not survive: server assigns the default.
        u.setRoleEntity(admin);
        return u;
    }

    @Test
    void create_user_with_member_default_gets_member() throws Exception {
        ResUser created = userService.create_user(signup(nextEmail()));
        User guestCreated = guestOtpService.createUser_Guest(guest(nextEmail()));
        User socialCreated = userService.create_user_default_role(socialSignupEntity(nextEmail()));

        assertEquals(member.getId(), created.getRoleId());
        assertEquals(member.getId(), roleIdOfUser(created.getId()));
        assertEquals(member.getRoleName(), roleNameLoadedWithUser(created.getId()));
        assertEquals(member.getId(), roleIdOfUser(guestCreated.getId()));
        assertEquals(member.getId(), roleIdOfUser(socialCreated.getId()));
    }

    @Test
    void change_default_to_viewer_then_create_user_gets_viewer() throws Exception {
        ResUser before = userService.create_user(signup(nextEmail()));
        Map<Long, Long> fixtureUsersBefore = userRoleSnapshot();

        loginAs(adminUser);
        roleService.set_default_role(viewer.getId());

        ResUser after = userService.create_user(signup(nextEmail()));
        User guestAfter = guestOtpService.createUser_Guest(guest(nextEmail()));

        assertEquals(viewer.getId(), roleIdOfUser(after.getId()));
        assertEquals(viewer.getId(), roleIdOfUser(guestAfter.getId()));
        assertEquals(member.getId(), roleIdOfUser(before.getId()), "previously created user keeps Member");
        assertEquals(fixtureUsersBefore, userRoleSnapshot());
    }

    @Test
    void ordinary_signup_cannot_choose_its_role() throws Exception {
        String email = nextEmail();
        String body = "{"
                + "\"email\":\"" + email + "\","
                + "\"fullName\":\"Sneaky\","
                + "\"username\":\"rdt_" + tag + "_sneaky\","
                + "\"password\":\"123456\","
                + "\"phone\":\"0900000003\","
                + "\"roleId\":" + admin.getId() + ","
                + "\"role\":\"" + admin.getRoleName() + "\","
                + "\"roleEntity\":{\"id\":" + admin.getId() + "}"
                + "}";

        mockMvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleId").value(member.getId()));

        Long savedRole = jdbc.queryForObject("SELECT role_id FROM users WHERE email = ?", Long.class, email);
        assertEquals(member.getId(), savedRole, "signup must get the default, never the requested Admin role");
    }

    @Test
    void no_default_returns_error_and_creates_no_user() throws Exception {
        jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");

        String e1 = nextEmail();
        assertThrows(Confict.class, () -> userService.create_user(signup(e1)));
        assertFalse(userExistsByEmail(e1));

        String e2 = nextEmail();
        assertThrows(Confict.class, () -> guestOtpService.createUser_Guest(guest(e2)));
        assertFalse(userExistsByEmail(e2));

        String e3 = nextEmail();
        assertThrows(Confict.class, () -> userService.create_user_default_role(socialSignupEntity(e3)));
        assertFalse(userExistsByEmail(e3));

        String e4 = nextEmail();
        String body = "{\"email\":\"" + e4 + "\",\"fullName\":\"X\",\"username\":\"rdt_" + tag + "_x\","
                + "\"password\":\"123456\",\"phone\":\"0900000004\"}";
        mockMvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.statuscode").value(409));
        assertFalse(userExistsByEmail(e4));
        assertTrue(defaultIds().isEmpty());
    }

    // The shared dev DB cannot be emptied, so this reproduces "no default
    // yet" (the state of an empty / pre-feature DB after seedRoles) and runs
    // the real seed steps StartupRunner.run() calls.
    @Test
    void seed_on_db_without_default_yields_exactly_one_default_and_user_creation_works() throws Exception {
        jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");
        assertTrue(defaultIds().isEmpty());

        ReflectionTestUtils.invokeMethod(startupRunner, "seedDefaultRole");
        ReflectionTestUtils.invokeMethod(startupRunner, "ensureSingleDefaultRoleGuard"); // idempotent

        Long customerId = jdbc.queryForObject("SELECT roleid FROM roles WHERE role_name = 'CUSTOMER'", Long.class);
        assertEquals(List.of(customerId), defaultIds());
        assertEquals(1L, roleRepository.countDefaultGuardColumn());
        assertEquals(1L, roleRepository.countDefaultGuardIndex());

        ResUser created = userService.create_user(signup(nextEmail()));
        assertEquals(customerId, roleIdOfUser(created.getId()));
    }
}
