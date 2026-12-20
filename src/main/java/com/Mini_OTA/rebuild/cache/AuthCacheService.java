package com.Mini_OTA.rebuild.cache;

import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

// Redis cache for the data every authenticated request needs (read by CustomJwtAuthenticationConverter
// and PasswordChangeRequiredFilter):
//   auth:user:{userId} -> {"userId":101,"roleId":2,"requirePasswordChange":true,"tokenVersion":3}
//   auth:role:{roleId} -> ["BOOKING_READ_OWN","REVIEW_CREATE"]
// First request loads from DB and stores in Redis; later requests read Redis only.
// Writers (UserService, RoleService, PasswordResetService) call evict* after changing the data.
// Redis errors fall back to the DB so auth keeps working if Redis is down.
// Off when app.cache.enabled=false or (dev, allow-bypass) the request has X-No-Cache: true.
@Component
public class AuthCacheService {
    private static final Logger log = LoggerFactory.getLogger(AuthCacheService.class);
    private static final String USER_PREFIX = "auth:user:";
    private static final String ROLE_PREFIX = "auth:role:";
    private static final String REQUEST_ATTR_PREFIX = "auth.user.";
    private static final TypeReference<Set<String>> STRING_SET = new TypeReference<>() {
    };

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final UserRepository userRepository;
    private final PermissionsRepository permissionsRepository;
    private final CacheBypass cacheBypass;
    private final Duration ttl;

    public AuthCacheService(StringRedisTemplate redis, ObjectMapper mapper, UserRepository userRepository,
                            PermissionsRepository permissionsRepository, CacheBypass cacheBypass,
                            @Value("${app.auth-cache.ttl:30m}") Duration ttl) {
        this.redis = redis;
        this.mapper = mapper;
        this.userRepository = userRepository;
        this.permissionsRepository = permissionsRepository;
        this.cacheBypass = cacheBypass;
        this.ttl = ttl;
    }

    // Empty if the user doesn't exist (not cached).
    // Several filters ask for the same user in one request (converter, then PasswordChangeRequiredFilter):
    // the first call's result is kept on the request, so later calls skip Redis and don't log a 2nd HIT.
    public Optional<AuthUserSnapshot> getUser(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        String attrName = REQUEST_ATTR_PREFIX + userId;
        if (attrs != null && attrs.getAttribute(attrName, RequestAttributes.SCOPE_REQUEST) instanceof AuthUserSnapshot inRequest) {
            return Optional.of(inRequest);
        }
        Optional<AuthUserSnapshot> result = loadUser(userId);
        if (attrs != null) {
            result.ifPresent(snapshot -> attrs.setAttribute(attrName, snapshot, RequestAttributes.SCOPE_REQUEST));
        }
        return result;
    }

    private Optional<AuthUserSnapshot> loadUser(Long userId) {
        if (cacheBypass.isOn()) {
            return userRepository.findAuthSnapshot(userId);
        }
        String key = USER_PREFIX + userId;
        AuthUserSnapshot cached = readUserSnapshot(key);
        CacheStatus.mark("authUser", cached != null);
        if (cached != null) {
            return Optional.of(cached);
        }
        Optional<AuthUserSnapshot> fromDb = userRepository.findAuthSnapshot(userId);
        fromDb.ifPresent(snapshot -> write(key, snapshot));
        return fromDb;
    }

    // Permission names of a role; empty for a user without a role.
    public Set<String> getRolePermissions(Long roleId) {
        if (roleId == null) {
            return Set.of();
        }
        if (cacheBypass.isOn()) {
            return permissionsRepository.findPermissionNamesByRoleId(roleId);
        }
        String key = ROLE_PREFIX + roleId;
        Set<String> cached = read(key, STRING_SET);
        CacheStatus.mark("authRole", cached != null);
        if (cached != null) {
            return cached;
        }
        Set<String> fromDb = permissionsRepository.findPermissionNamesByRoleId(roleId);
        write(key, fromDb);
        return fromDb;
    }

    public void evictUser(Long userId) {
        if (userId != null) {
            evictUsers(List.of(userId));
        }
    }

    public void evictUsers(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        List<String> keys = userIds.stream().map(id -> USER_PREFIX + id).toList();
        deleteAfterCommit(keys);
    }

    public void evictRole(Long roleId) {
        if (roleId != null) {
            deleteAfterCommit(List.of(ROLE_PREFIX + roleId));
        }
    }

    // Inside a transaction: delete after commit, so a concurrent request can't re-cache the old row
    // between our delete and the commit. Outside a transaction: delete now.
    private void deleteAfterCommit(List<String> keys) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    delete(keys);
                }
            });
        } else {
            delete(keys);
        }
    }

    private void delete(List<String> keys) {
        try {
            redis.delete(keys);
        } catch (RuntimeException e) {
            log.warn("Auth cache: failed to delete {} ({}); entries expire after {}", keys, e.getMessage(), ttl);
        }
    }

    // An entry written before tokenVersion existed ({"userId":..,"roleId":..,"requirePasswordChange":..})
    // would otherwise deserialize with tokenVersion=0 and wrongly accept/revoke tokens: treat it as a miss
    // so it is reloaded from the DB and overwritten.
    private AuthUserSnapshot readUserSnapshot(String key) {
        String json = get(key);
        if (json == null) {
            return null;
        }
        return parse(key, () -> {
            JsonNode node = mapper.readTree(json);
            if (node == null || !node.isObject() || !node.hasNonNull("userId") || !node.hasNonNull("tokenVersion")
                    || !node.get("tokenVersion").isIntegralNumber()) {
                log.info("Auth cache: outdated entry in {} (no tokenVersion), reloading from DB", key);
                return null;
            }
            return mapper.treeToValue(node, AuthUserSnapshot.class);
        });
    }

    private <T> T read(String key, TypeReference<T> type) {
        String json = get(key);
        return json == null ? null : parse(key, () -> mapper.readValue(json, type));
    }

    private String get(String key) {
        try {
            return redis.opsForValue().get(key);
        } catch (RuntimeException e) {
            log.warn("Auth cache: Redis read failed for {} ({}), using DB", key, e.getMessage());
            return null;
        }
    }

    private <T> T parse(String key, Supplier<T> parser) {
        try {
            return parser.get();
        } catch (RuntimeException e) {
            log.warn("Auth cache: bad JSON in {} ({}), reloading from DB", key, e.getMessage());
            return null;
        }
    }

    private void write(String key, Object value) {
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(value), ttl);
        } catch (RuntimeException e) {
            log.warn("Auth cache: Redis write failed for {} ({})", key, e.getMessage());
        }
    }
}
