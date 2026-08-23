package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.request.Role.RoleCreateRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RolePermissionRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RoleUpdateRequest;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RoleService {
    private final RoleRepository roleRepository;
    private final PermissionsRepository permissionsRepository;

    public RoleService(RoleRepository roleRepository, PermissionsRepository permissionsRepository) {
        this.roleRepository = roleRepository;
        this.permissionsRepository = permissionsRepository;
    }
    //create role
    //assign permission to role
    @Transactional
    public Role create(RoleCreateRequest roleCreateRequest) throws NotFound {
        List<Permission> permissions=permissionsRepository.findAllById(roleCreateRequest.getPermissionIds());
        Set<Permission> permissionSet=Set.copyOf(permissions);
        Set<Long> permissionIdSet=permissionSet.stream().map(Permission::getId).collect(Collectors.toSet());
        if (!permissionIdSet.containsAll(roleCreateRequest.getPermissionIds())){
            throw new NotFound("Permission not found");
        }
        Role role=new Role();
        role.setRoleName(roleCreateRequest.getRoleName());
        role.setPermissions(permissionSet);
        role.setDescription(roleCreateRequest.getDescription());
        role.setLevel(roleCreateRequest.getLevel());
        return this.roleRepository.save(role);
    }
    //fetch role by id
    public Role fetch_role(Long id) throws NotFound{
        return this.roleRepository.findRoleById(id).orElseThrow(()->new NotFound("Role not found"));
    }
    //get all role
    public List<Role> get_all_role(){
        return this.roleRepository.findAllRoles();
    }
    //update role exclude permission
    public Role update_role(RoleUpdateRequest roleUpdateRequest,Long id) throws NotFound{
        Optional<Role> optionalRole=this.roleRepository.findById(id);
        if (optionalRole.isEmpty()){
            throw new NotFound("Role not found");
        }
        Role role=optionalRole.get();
        if (roleUpdateRequest.getDescription()!=null){
            role.setDescription(roleUpdateRequest.getDescription());
        }
        if (roleUpdateRequest.getActive()!=null){
            role.setActive(roleUpdateRequest.getActive());
        }
        if (roleUpdateRequest.getLevel()!=null){
            role.setLevel(roleUpdateRequest.getLevel());
        }
        return this.roleRepository.save(role);
    }
    //detele role
    public void delete_role(Long id) throws NotFound{
        Role role=this.roleRepository.findRoleById(id).orElseThrow(()->new NotFound("Role not found"));
        this.roleRepository.delete(role);

    }
    //replace role permission from FE
    public Role replace_role_permission(RolePermissionRequest rolePermissionRequest,Long id) throws NotFound,Exception{
        Role role=this.roleRepository.findRoleById(id).orElseThrow(()->new NotFound("Role not found"));
        //find permission from FE
        Set<Permission> permissions=new HashSet<>(this.permissionsRepository.findAllById(rolePermissionRequest.getPermissionIds()));
        Set<Long> permissionIdSet=permissions.stream().map(Permission::getId).collect(Collectors.toSet());
        if (!permissionIdSet.containsAll(rolePermissionRequest.getPermissionIds())){
            throw new NotFound("Permission not found");
        }
        //find permission in role
        Set<Permission> rolepermissionSet=role.getPermissions();

        if (permissions.equals(rolepermissionSet)){
            throw new ExceptMessage("Nothing change the permissions");
        }
        role.setPermissions(permissions);
        return this.roleRepository.save(role);
    }
}
