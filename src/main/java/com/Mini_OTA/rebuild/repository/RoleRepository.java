package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
