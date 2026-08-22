package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import org.springframework.stereotype.Service;

@Service
public class RoleService {
    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }
    //create role
    //assign permission to role
    public Role create(){}
    //fetch role by id
    public Role fetch_role(){}
    //get all role
    public Role get_all_role(){}
    //update role exclude permission
    public Role update_role(){}
    //detele role
    public Role delete_role(){}
    //replace role permission from FE
    public Role replace_role_permission(){}
    //add permission to roleS
    public Role addPermissionsToRole(){}
}
