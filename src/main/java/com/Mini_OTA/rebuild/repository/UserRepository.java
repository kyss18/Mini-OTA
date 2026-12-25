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

    @Query("select new com.Mini_OTA.rebuild.cache.AuthUserSnapshot(u.id, r.id, "
            + "coalesce(u.requirePasswordChange, false), u.tokenVersion) "
            + "from User u left join u.roleEntity r where u.id = :id")
    Optional<AuthUserSnapshot> findAuthSnapshot(@Param("id") Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update User u set u.tokenVersion = u.tokenVersion + 1 where u.id = :id")
    int incrementTokenVersion(@Param("id") Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update User u set u.refreshToken = null, u.tokenVersion = u.tokenVersion + 1 where u.id = :id")
    int logoutAndIncrementTokenVersion(@Param("id") Long id);

    @Modifying(flushAutomatically = true)
    @Query("update User u set u.tokenVersion = u.tokenVersion + 1 where u.roleEntity.id = :roleId")
    int incrementTokenVersionByRole(@Param("roleId") Long roleId);

    @Query("select u.id from User u where u.roleEntity = :role")
    List<Long> findIdsByRole(@Param("role") Role role);

    @Query(value = """
            SELECT DISTINCT LOWER(TRIM(SUBSTRING_INDEX(email, '@', -1))) AS domain
            FROM users
            WHERE email LIKE '%_@_%'
              AND TRIM(SUBSTRING_INDEX(email, '@', -1)) <> ''
            ORDER BY domain ASC
            """, nativeQuery = true)
    List<String> findDistinctEmailDomains();

    @Modifying(flushAutomatically = true)
    @Query("update User u set u.roleEntity = :newRole where u.roleEntity = :oldRole")
    int reassignRole(@Param("oldRole") Role oldRole, @Param("newRole") Role newRole);

}

