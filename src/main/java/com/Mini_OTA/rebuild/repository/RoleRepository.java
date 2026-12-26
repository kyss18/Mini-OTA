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
    @Query("select distinct r from Role r join fetch r.permissions left join fetch r.users where r.level > :level order by r.level ASC")
    List<Role> findAllRolesBelowLevel(@Param("level") Integer level);
    @Query("select r from Role r join fetch r.permissions left join fetch r.users where r.id=:id")
    Optional<Role> findRoleById(Long id);
    boolean existsByRoleName(String roleName);
    @Query("select min (r.level) from Role r join r.users user where user.id=:id")
    Integer findRoleLevel(Long id);
   Optional<Role> findByRoleName(String roleName);

    @Modifying
    @Query(value = "DELETE FROM user_roles WHERE role_id = :roleId", nativeQuery = true)
    void unlinkRoleFromAllUsers(@Param("roleId") Long roleId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Role r where r.isDefault = true")
    Optional<Role> findDefaultForUpdate();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Role r where r.id = :id")
    Optional<Role> findByIdForUpdate(@Param("id") Long id);

    List<Role> findAllByIsDefaultTrue();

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
