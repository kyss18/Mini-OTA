package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.cache.AuthUserSnapshot;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByEmail(String email);
    Optional<User> findByRefreshTokenAndEmail(String ref, String email);
    boolean existsByEmail(String email);
    List<User> findByEmailStartingWith(String prefix);
    long countByHotelIsNotNull();
    @Query("select u from User u left join fetch u.roleEntity r left join fetch r.permissions where u.email=:email")
    Optional<User> findByEmailGetPermission(String email);
    @Query("select u from User u left join fetch u.roleEntity r where u.id=:id")
    Optional<User> updateUserALL(Long id);

    @Query("select u from User u left join fetch u.roleEntity where u.id in :ids")
    List<User> findAllWithRoleByIdIn(@Param("ids") Set<Long> ids);

    boolean existsByIdAndRequirePasswordChangeTrue(Long id);

    // AuthCacheService: value of Redis key auth:user:{id}.
    // coalesce: a legacy NULL require_password_change reads as false.
    @Query("select new com.Mini_OTA.rebuild.cache.AuthUserSnapshot(u.id, r.id, "
            + "coalesce(u.requirePasswordChange, false), u.tokenVersion) "
            + "from User u left join u.roleEntity r where u.id = :id")
    Optional<AuthUserSnapshot> findAuthSnapshot(@Param("id") Long id);

    // JWT revocation: atomic +1 of users.token_version. Bulk updates bypass the persistence context, so
    // pending changes are flushed first and the context is cleared afterwards (a managed User would
    // otherwise keep, and could later write back, its stale tokenVersion). Use only where the method does
    // not keep working with already-loaded User entities; methods that save a loaded User bump the
    // entity field instead (User.incrementTokenVersion()).
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update User u set u.tokenVersion = u.tokenVersion + 1 where u.id = :id")
    int incrementTokenVersion(@Param("id") Long id);

    // Event #7 (logout): clear the stored refresh token and +1 token_version in ONE atomic UPDATE, so two
    // concurrent logouts both count (no lost update). Same flush/clear rules as incrementTokenVersion.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update User u set u.refreshToken = null, u.tokenVersion = u.tokenVersion + 1 where u.id = :id")
    int logoutAndIncrementTokenVersion(@Param("id") Long id);

    // Event #11 (role permissions edited): +1 for every user holding the role. No clear: the callers
    // don't modify User entities afterwards, so a stale managed User is never dirty and never written back.
    @Modifying(flushAutomatically = true)
    @Query("update User u set u.tokenVersion = u.tokenVersion + 1 where u.roleEntity.id = :roleId")
    int incrementTokenVersionByRole(@Param("roleId") Long roleId);

    // RoleService.delete_role: whose auth:user cache to evict before the bulk reassign.
    @Query("select u.id from User u where u.roleEntity = :role")
    List<Long> findIdsByRole(@Param("role") Role role);

    // GET /admin/users/email-domains. Native because JPQL has no SUBSTRING_INDEX.
    // LIKE '%_@_%' drops NULL, "", no-'@', "abc@" and "@x"; the extra check drops a domain
    // that is blank after TRIM (e.g. "abc@ " or "a@b@"). Domain = text after the LAST '@'.
    @Query(value = """
            SELECT DISTINCT LOWER(TRIM(SUBSTRING_INDEX(email, '@', -1))) AS domain
            FROM users
            WHERE email LIKE '%_@_%'
              AND TRIM(SUBSTRING_INDEX(email, '@', -1)) <> ''
            ORDER BY domain ASC
            """, nativeQuery = true)
    List<String> findDistinctEmailDomains();

    // RoleService.delete_role: move every user of the deleted role to the
    // default role in ONE statement, before the role row is removed.
    @Modifying(flushAutomatically = true)
    @Query("update User u set u.roleEntity = :newRole where u.roleEntity = :oldRole")
    int reassignRole(@Param("oldRole") Role oldRole, @Param("newRole") Role newRole);

}

