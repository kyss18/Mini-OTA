package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;


@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    @Query("select r from Role r join fetch r.permissions left join fetch r.users")
    List<Role> findAllRoles();
    @Query("select r from Role r join fetch r.permissions left join fetch r.users where r.id=:id")
    Optional<Role> findRoleById(Long id);
    boolean existsByRoleName(String roleName);
    @Query("select min (r.level) from Role r join r.users user where user.id=:id")
    Integer findRoleLevel(Long id);
   Optional<Role> findByRoleName(String roleName);
}
