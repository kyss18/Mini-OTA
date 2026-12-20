package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Set;

@Repository
public interface PermissionsRepository extends JpaRepository<Permission, Long>, JpaSpecificationExecutor<Permission> {
    @Query("select distinct p from Permission p join p.roles pr join pr.users user where user.id=:id ")
    Set<Permission> findAllPermissionsByUser(Long id);

    // AuthCacheService: value of Redis key auth:role:{roleId}.
    @Query("select p.permissionName from Role r join r.permissions p where r.id = :roleId")
    Set<String> findPermissionNamesByRoleId(@Param("roleId") Long roleId);

}
