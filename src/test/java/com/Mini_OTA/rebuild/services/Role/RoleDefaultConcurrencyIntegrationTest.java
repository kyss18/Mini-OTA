package com.Mini_OTA.rebuild.services.Role;

import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.request.Users.ReqCreateUserDTO;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// setDefalutRole_test.md — "Database and concurrency" table. Real MySQL,
// each request on its own thread / transaction / connection (latched start),
// committed state checked afterwards. Races are repeated over fresh fixtures.
@Tag("mysql")
public class RoleDefaultConcurrencyIntegrationTest extends RoleDefaultFixture {
    private static final int ROUNDS = 4;

    private void freshFixture() {
        tearDownFixture();
        setUpFixture();
    }

    private ReqCreateUserDTO signup(String email) {
        ReqCreateUserDTO req = new ReqCreateUserDTO();
        req.setEmail(email);
        req.setFullName("Race User");
        req.setUsername("rdt_" + tag + "_race");
        req.setPassword("123456");
        req.setPhone("0900000009");
        return req;
    }

    @Test
    void db_rejects_a_second_default_written_directly() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE roles SET is_default = 1 WHERE roleid = ?", viewer.getId()));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("INSERT INTO roles (active, description, level, role_name, is_default) "
                        + "VALUES (1, 'x', 9, ?, 1)", ROLE_PREFIX + "DUP_" + tag));

        assertEquals(List.of(member.getId()), defaultIds());
    }

    @Test
    void db_rejects_two_concurrent_direct_default_writes_on_separate_connections() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            if (round > 0) freshFixture();
            jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1"); // committed: no default
            assertTrue(defaultIds().isEmpty());

            List<String> results = race(List.<Callable<?>>of(
                    () -> tx().execute(st -> {
                        jdbc.update("UPDATE roles SET is_default = 1 WHERE roleid = ?", viewer.getId());
                        sleepQuietly(200); // keep the transaction open so the writes overlap
                        return null;
                    }),
                    () -> tx().execute(st -> {
                        jdbc.update("UPDATE roles SET is_default = 1 WHERE roleid = ?", editor.getId());
                        sleepQuietly(200);
                        return null;
                    })));

            assertEquals(1, results.stream().filter("OK"::equals).count(), "round " + round + " " + results);
            String failed = results.stream().filter(r -> !r.equals("OK")).findFirst().orElseThrow();
            // InnoDB rejects the overlapping write either with a duplicate-key
            // error on the unique guard or by rolling it back as a deadlock
            // victim while it waits on that same index entry.
            assertTrue(Set.of("DuplicateKeyException", "DataIntegrityViolationException",
                            "CannotAcquireLockException", "DeadlockLoserDataAccessException").contains(failed),
                    "round " + round + ": loser must be rejected by the database, got " + failed);
            List<Long> defaults = defaultIds();
            assertEquals(1, defaults.size(), "round " + round + " defaults=" + defaults);
            assertTrue(Set.of(viewer.getId(), editor.getId()).contains(defaults.get(0)));
        }
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void two_concurrent_set_default_requests_leave_exactly_one_default() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            if (round > 0) freshFixture();
            List<String> results = race(List.<Callable<?>>of(
                    as(adminUser, () -> roleService.set_default_role(viewer.getId())),
                    as(adminUser, () -> roleService.set_default_role(editor.getId()))));

            assertEquals(List.of("OK", "OK"), results, "round " + round);
            List<Long> defaults = defaultIds();
            assertEquals(1, defaults.size(), "round " + round + " defaults=" + defaults);
            assertTrue(Set.of(viewer.getId(), editor.getId()).contains(defaults.get(0)),
                    "round " + round + ": final default must be the last committed request's role");
            assertFalse(roleFlagSnapshot().get(member.getId()), "round " + round + ": Member must be cleared");
        }
    }

    @Test
    void set_editor_default_vs_delete_editor() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            if (round > 0) freshFixture();
            List<String> results = race(List.<Callable<?>>of(
                    as(adminUser, () -> roleService.set_default_role(editor.getId())),
                    as(adminUser, () -> { roleService.delete_role(editor.getId()); return null; })));
            String set = results.get(0), del = results.get(1);

            if (set.equals("OK")) {
                // default change first -> delete rejected, nothing deleted
                assertEquals("Confict", del, "round " + round);
                assertTrue(roleExists(editor.getId()));
                assertEquals(List.of(editor.getId()), defaultIds());
                assertEquals(editor.getId(), roleIdOfUser(editor1.getId()));
                assertEquals(editor.getId(), roleIdOfUser(editor2.getId()));
            } else {
                // delete first -> selecting Editor fails
                assertEquals("OK", del, "round " + round + " set=" + set);
                assertEquals("NotFound", set, "round " + round);
                assertFalse(roleExists(editor.getId()));
                assertEquals(List.of(member.getId()), defaultIds());
                assertEquals(member.getId(), roleIdOfUser(editor1.getId()));
                assertEquals(member.getId(), roleIdOfUser(editor2.getId()));
            }
        }
    }

    @Test
    void change_default_while_creating_user() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            if (round > 0) freshFixture();
            AtomicReference<ResUser> created = new AtomicReference<>();
            String email = nextEmail();
            List<String> results = race(List.<Callable<?>>of(
                    as(adminUser, () -> roleService.set_default_role(viewer.getId())),
                    () -> { created.set(userService.create_user(signup(email))); return null; }));

            assertEquals(List.of("OK", "OK"), results, "round " + round);
            Long roleId = roleIdOfUser(created.get().getId());
            assertTrue(Set.of(member.getId(), viewer.getId()).contains(roleId), "round " + round);
            assertTrue(roleExists(roleId));
            assertEquals(List.of(viewer.getId()), defaultIds());
        }
    }

    @Test
    void change_default_member_to_viewer_while_deleting_editor() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            if (round > 0) freshFixture();
            List<String> results = race(List.<Callable<?>>of(
                    as(adminUser, () -> roleService.set_default_role(viewer.getId())),
                    as(adminUser, () -> { roleService.delete_role(editor.getId()); return null; })));

            assertEquals(List.of("OK", "OK"), results, "round " + round);
            assertFalse(roleExists(editor.getId()));
            Long r1 = roleIdOfUser(editor1.getId());
            Long r2 = roleIdOfUser(editor2.getId());
            assertEquals(r1, r2, "round " + round + ": both Editors must move to the same fallback");
            assertTrue(Set.of(member.getId(), viewer.getId()).contains(r1), "round " + round);
            assertEquals(List.of(viewer.getId()), defaultIds());
        }
    }

    @Test
    void create_user_while_deleting_former_default_role() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            if (round > 0) freshFixture();
            // Editor served as default, then Member took over again.
            loginAs(adminUser);
            roleService.set_default_role(editor.getId());
            roleService.set_default_role(member.getId());
            Role formerDefault = editor;

            AtomicReference<ResUser> created = new AtomicReference<>();
            String email = nextEmail();
            List<String> results = race(List.<Callable<?>>of(
                    () -> { created.set(userService.create_user(signup(email))); return null; },
                    as(adminUser, () -> { roleService.delete_role(formerDefault.getId()); return null; })));

            assertEquals(List.of("OK", "OK"), results, "round " + round);
            assertFalse(roleExists(formerDefault.getId()));
            Long roleId = roleIdOfUser(created.get().getId());
            assertNotNull(roleId);
            assertTrue(roleExists(roleId));
            Long pointingAtDeleted = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM users WHERE role_id = ?", Long.class, formerDefault.getId());
            assertEquals(0L, pointingAtDeleted);
        }
    }
}
