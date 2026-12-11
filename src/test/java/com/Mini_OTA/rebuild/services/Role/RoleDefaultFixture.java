package com.Mini_OTA.rebuild.services.Role;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.RoleService;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

// Shared fixture for docs/modules/Role/setDefalutRole_test.md.
//
// Runs on the REAL MySQL (application.properties / .env) without
// @Transactional, like PaymentConcurrencyIntegrationTest: requests go through
// MockMvc / separate threads and must see each other's commits.
//
// Fixture per test (fresh, unique names, levels as in the spec):
//   Owner L1 | Admin L2 | Editor L3 | Member L4 (default) | Viewer L5
//   users: adminUser(Admin), editor1+editor2(Editor), memberUser(Member), viewerUser(Viewer)
// The real default (CUSTOMER) is un-flagged for the duration of the test and
// restored in @AfterEach; every fixture row is deleted afterwards.
// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@AutoConfigureMockMvc
abstract class RoleDefaultFixture {
    static final String ROLE_PREFIX = "RDT_";
    static final String EMAIL_PREFIX = "rdt.";

    @Autowired protected RoleRepository roleRepository;
    @Autowired protected UserRepository userRepository;
    @Autowired protected PermissionsRepository permissionsRepository;
    @Autowired protected RoleService roleService;
    @Autowired protected UserService userService;
    @Autowired protected JwtUtils jwtUtils;
    @Autowired protected MockMvc mockMvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected PlatformTransactionManager transactionManager;
    @Autowired protected PasswordEncoder passwordEncoder;

    protected String tag;
    protected Long originalDefaultId;
    protected Role owner, admin, editor, member, viewer;
    protected User adminUser, editor1, editor2, memberUser, viewerUser;
    protected final List<Long> roleIds = new ArrayList<>();
    protected final List<Long> userIds = new ArrayList<>();
    private int emailSeq;

    @BeforeEach
    void buildFixture() {
        setUpFixture();
    }

    @AfterEach
    void dropFixture() {
        SecurityContextHolder.clearContext();
        tearDownFixture();
    }

    protected TransactionTemplate tx() {
        return new TransactionTemplate(transactionManager);
    }

    protected void setUpFixture() {
        tag = UUID.randomUUID().toString().substring(0, 8);
        emailSeq = 0;
        roleIds.clear();
        userIds.clear();
        removeLeftoversFromCrashedRuns();
        tx().executeWithoutResult(s -> {
            List<Long> defaults = defaultIds();
            originalDefaultId = defaults.isEmpty() ? null : defaults.get(0);
            if (originalDefaultId == null) {
                originalDefaultId = roleRepository.findByRoleName("CUSTOMER").map(Role::getId).orElse(null);
            }
            jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");

            owner = newRole("OWNER", 1, false, "ROLE_CREATE", "ROLE_READ", "ROLE_UPDATE", "ROLE_DELETE", "ROLE_ASSIGN_PERMISSION");
            admin = newRole("ADMIN", 2, false, "ROLE_READ", "ROLE_UPDATE", "ROLE_DELETE");
            editor = newRole("EDITOR", 3, false, "WISHLIST_READ", "WISHLIST_CREATE", "VIEW_READ");
            member = newRole("MEMBER", 4, true, "WISHLIST_READ");
            viewer = newRole("VIEWER", 5, false, "VIEW_READ");

            adminUser = newUser(admin);
            editor1 = newUser(editor);
            editor2 = newUser(editor);
            memberUser = newUser(member);
            viewerUser = newUser(viewer);
        });
    }

    protected void tearDownFixture() {
        tx().executeWithoutResult(s -> {
            jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");
            deleteFixtureRows(roleIds, userIds, EMAIL_PREFIX + tag + ".%");
            if (originalDefaultId != null) {
                jdbc.update("UPDATE roles SET is_default = 1 WHERE roleid = ?", originalDefaultId);
            }
        });
        roleIds.clear();
        userIds.clear();
    }

    private void removeLeftoversFromCrashedRuns() {
        List<Long> stale = jdbc.queryForList("SELECT roleid FROM roles WHERE role_name LIKE 'RDT\\_%'", Long.class);
        boolean staleDefault = !jdbc.queryForList(
                "SELECT roleid FROM roles WHERE is_default = 1 AND role_name LIKE 'RDT\\_%'", Long.class).isEmpty();
        tx().executeWithoutResult(s -> {
            if (staleDefault) {
                jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");
                jdbc.update("UPDATE roles SET is_default = 1 WHERE role_name = 'CUSTOMER'");
            }
            deleteFixtureRows(stale, List.of(), EMAIL_PREFIX + "%");
        });
    }

    private void deleteFixtureRows(List<Long> roles, List<Long> users, String emailLike) {
        jdbc.update("DELETE FROM users WHERE email LIKE ?", emailLike);
        if (!users.isEmpty()) {
            jdbc.update("DELETE FROM users WHERE id IN (" + in(users) + ")");
        }
        if (!roles.isEmpty()) {
            jdbc.update("DELETE FROM users WHERE role_id IN (" + in(roles) + ")");
            jdbc.update("DELETE FROM role_permissions WHERE roleid IN (" + in(roles) + ")");
            jdbc.update("DELETE FROM roles WHERE roleid IN (" + in(roles) + ")");
        }
    }

    private static String in(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    // ------------------------------------------------------------------ builders

    protected Role newRole(String name, int level, boolean isDefault, String... permissionNames) {
        Map<String, Permission> byName = permissionsRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getPermissionName, p -> p));
        Set<Permission> perms = new HashSet<>();
        for (String n : permissionNames) {
            Permission p = byName.get(n);
            if (p == null) throw new IllegalStateException("Permission not seeded: " + n);
            perms.add(p);
        }
        Role role = new Role();
        role.setRoleName(ROLE_PREFIX + name + "_" + tag);
        role.setLevel(level);
        role.setActive(true);
        role.setIsDefault(isDefault);
        role.setDescription("setDefalutRole_test fixture");
        role.setPermissions(perms);
        Role saved = roleRepository.save(role);
        roleIds.add(saved.getId());
        return saved;
    }

    protected Role newRoleCommitted(String name, int level, String... permissionNames) {
        return tx().execute(s -> newRole(name, level, false, permissionNames));
    }

    protected String nextEmail() {
        return EMAIL_PREFIX + tag + "." + (++emailSeq) + "@miniota.com";
    }

    protected User newUser(Role role) {
        User user = new User();
        user.setEmail(nextEmail());
        user.setFullName("Fixture User");
        user.setPhone("0900000000");
        user.setUserName("rdt_" + tag + "_" + emailSeq);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRoleEntity(role);
        User saved = userRepository.save(user);
        userIds.add(saved.getId());
        return saved;
    }

    protected User newUserCommitted(Role role) {
        return tx().execute(s -> newUser(role));
    }

    // ------------------------------------------------------------------ auth

    protected String bearer(User user) {
        return "Bearer " + jwtUtils.createAccessToken(user);
    }

    // Service-level calls read the caller through JwtUtils.getIdUserLogin(),
    // which reads the thread's SecurityContext — set it the way the resource
    // server would (JwtAuthenticationToken with a "user.id" claim).
    protected static void loginAs(User user) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS512")
                .subject(user.getEmail())
                .claim("user", Map.of("id", user.getId()))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(600))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }

    // ------------------------------------------------------------------ DB state (committed)

    protected List<Long> defaultIds() {
        return jdbc.queryForList("SELECT roleid FROM roles WHERE is_default = 1 ORDER BY roleid", Long.class);
    }

    protected boolean roleExists(Long roleId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM roles WHERE roleid = ?", Long.class, roleId) == 1L;
    }

    protected Long roleIdOfUser(Long userId) {
        return jdbc.queryForObject("SELECT role_id FROM users WHERE id = ?", Long.class, userId);
    }

    protected boolean userExistsByEmail(String email) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = ?", Long.class, email) > 0;
    }

    // userId -> roleId for every fixture user
    protected Map<Long, Long> userRoleSnapshot() {
        Map<Long, Long> snap = new TreeMap<>();
        for (Long id : userIds) {
            List<Long> r = jdbc.queryForList("SELECT role_id FROM users WHERE id = ?", Long.class, id);
            snap.put(id, r.isEmpty() ? null : r.get(0));
        }
        return snap;
    }

    // roleId -> is_default for every fixture role still present
    protected Map<Long, Boolean> roleFlagSnapshot() {
        Map<Long, Boolean> snap = new TreeMap<>();
        for (Long id : roleIds) {
            List<Boolean> r = jdbc.queryForList("SELECT is_default FROM roles WHERE roleid = ?", Boolean.class, id);
            if (!r.isEmpty()) snap.put(id, r.get(0));
        }
        return snap;
    }

    // Load the user through JPA and navigate to its role (what the app does).
    protected String roleNameLoadedWithUser(Long userId) {
        return tx().execute(s -> {
            User u = userRepository.findById(userId).orElseThrow();
            return u.getRoleEntity() == null ? null : u.getRoleEntity().getRoleName();
        });
    }

    protected long nonExistentRoleId() {
        Long max = jdbc.queryForObject("SELECT COALESCE(MAX(roleid), 0) FROM roles", Long.class);
        return max + 100_000L;
    }

    // ------------------------------------------------------------------ concurrency

    // Run the calls at the same moment (one latch), each on its own thread
    // (own transaction / connection). Returns "OK" or the exception's simple name.
    protected List<String> race(List<Callable<?>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<String>> futures = new ArrayList<>();
            for (Callable<?> task : tasks) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        task.call();
                        return "OK";
                    } catch (Throwable t) {
                        return t.getClass().getSimpleName();
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                }));
            }
            ready.await(10, TimeUnit.SECONDS);
            start.countDown();
            List<String> results = new ArrayList<>();
            for (Future<String> f : futures) {
                results.add(f.get(60, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    protected static <T> Callable<T> as(User caller, Callable<T> body) {
        return () -> {
            loginAs(caller);
            return body.call();
        };
    }
}
