package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;


@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    @Query("select r from Role r join fetch r.permissions left join fetch r.users order by r.level ASC ")
    List<Role> findAllRoles();
    // GET /api/v1/roles — only roles strictly below the caller (bigger level
    // number = less privilege). distinct: the two fetch joins multiply rows.
    @Query("select distinct r from Role r join fetch r.permissions left join fetch r.users where r.level > :level order by r.level ASC")
    List<Role> findAllRolesBelowLevel(@Param("level") Integer level);
    @Query("select r from Role r join fetch r.permissions left join fetch r.users where r.id=:id")
    Optional<Role> findRoleById(Long id);
    boolean existsByRoleName(String roleName);
    @Query("select min (r.level) from Role r join r.users user where user.id=:id")
    Integer findRoleLevel(Long id);
   Optional<Role> findByRoleName(String roleName);

    // Drop every user_roles link for this role in ONE statement (the join
    // table has no entity). Runs before roleRepository.delete(role) so the FK
    // user_roles.role_id -> Roles.RoleID is satisfied. Bypasses the
    // persistence context — fine here, delete_role loads no User entities.
    @Modifying
    @Query(value = "DELETE FROM user_roles WHERE role_id = :roleId", nativeQuery = true)
    void unlinkRoleFromAllUsers(@Param("roleId") Long roleId);

    // --- Default role -------------------------------------------------------
    // Every flow that reads or changes the default (set default, create user,
    // delete role) locks the CURRENT default first with SELECT ... FOR UPDATE,
    // then any other role it touches. Same lock order everywhere -> the three
    // flows serialize on the default row and cannot deadlock each other.
    // Only call inside a transaction.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Role r where r.isDefault = true")
    Optional<Role> findDefaultForUpdate();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Role r where r.id = :id")
    Optional<Role> findByIdForUpdate(@Param("id") Long id);

    List<Role> findAllByIsDefaultTrue();

    // DB-level "at most one default" guard (see StartupRunner.ensureSingleDefaultRoleGuard):
    // a STORED generated column that is 1 for the default row and NULL for
    // every other row, plus a UNIQUE index on it (MySQL allows many NULLs).
    @Query(value = "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
            + "AND LOWER(TABLE_NAME) = 'roles' AND COLUMN_NAME = 'default_guard'", nativeQuery = true)
    Long countDefaultGuardColumn();

    @Query(value = "SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() "
            + "AND LOWER(TABLE_NAME) = 'roles' AND INDEX_NAME = 'only_one_default'", nativeQuery = true)
    Long countDefaultGuardIndex();

    @Modifying
    @Query(value = "ALTER TABLE roles ADD COLUMN default_guard TINYINT "
            + "GENERATED ALWAYS AS (CASE WHEN is_default = 1 THEN 1 ELSE NULL END) STORED", nativeQuery = true)
    void addDefaultGuardColumn();

    @Modifying
    @Query(value = "CREATE UNIQUE INDEX only_one_default ON roles (default_guard)", nativeQuery = true)
    void addDefaultGuardIndex();
}
