package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface PermissionsRepository extends JpaRepository<Permission, Long>, JpaSpecificationExecutor<Permission> {

}
