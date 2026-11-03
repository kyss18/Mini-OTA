package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Role.RoleCreateRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RolePermissionRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RoleUpdateRequest;
import com.Mini_OTA.rebuild.records.CachedSystemConfig;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleService {
    private final RoleRepository roleRepository;
    private final PermissionsRepository permissionsRepository;
    private final UserRepository userRepository;
    private final SystemConfigService systemConfigService;
    //create role
    //assign permission to role
    @Transactional
    public Role create(RoleCreateRequest roleCreateRequest) throws NotFound,ExceptMessage,Forbidden {
        boolean existName= this.roleRepository.existsByRoleName(roleCreateRequest.getRoleName());
        if (existName){
            throw new ExceptMessage("Role name already exists");
        }
        Long id = JwtUtils.getIdUserLogin();;
        Integer level_user=this.roleRepository.findRoleLevel(id);
        Integer level_req=roleCreateRequest.getLevel();
        if (level_user>=level_req){
            throw new Forbidden("You don't have permission to create role at this level");
        }
        if (roleCreateRequest.getPermissionIds().isEmpty()){
            throw new ExceptMessage("Permission is required");
        }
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
    public Role update_role(RoleUpdateRequest roleUpdateRequest,Long id) throws NotFound,Forbidden {
        Optional<Role> optionalRole=this.roleRepository.findById(id);
        //level user role
        Long user_id= JwtUtils.getIdUserLogin();
        User user = userRepository.findById(user_id)
                .orElseThrow(() -> new NotFound("User not found"));
        if (optionalRole.isEmpty()){
            throw new NotFound("Role not found");
        }
        Role role=optionalRole.get();
            // User↔Role giờ là ManyToOne thật (1 user 1 role) — không còn
            // Set<Role> để .stream().min() nữa, đọc thẳng roleEntity.
            Role callerRole = user.getRoleEntity();
            Integer level_user = callerRole != null ? callerRole.getLevel() : 0;
            Integer level_exist=role.getLevel();
            if (level_user>=level_exist){
                throw new Forbidden("You don't have permission to update role at this level");}
            if (roleUpdateRequest.getLevel() != null) {
                if (roleUpdateRequest.getLevel() <= level_user) {
                    throw new Forbidden("You cannot assign an equal or higher role level");
                }
                role.setLevel(roleUpdateRequest.getLevel());
            }


        if (roleUpdateRequest.getDescription()!=null){
            role.setDescription(roleUpdateRequest.getDescription());
        }
        if (roleUpdateRequest.getActive()!=null){
            role.setActive(roleUpdateRequest.getActive());
        }
        return this.roleRepository.save(role);
    }
    //detele role
    // user_roles is owned by User.roles — Role.users is only the inverse side,
    // so Hibernate does NOT clear the join rows when the Role is removed and
    // MySQL rejects the delete (FK user_roles.role_id -> Roles.RoleID) as long
    // as any user still holds the role. Drop all links in one bulk statement
    // first, then delete the Role (Hibernate clears RolePermissions + Roles on
    // flush).
    @Transactional
    public void delete_role(Long id) throws NotFound{
        Role role=this.roleRepository.findRoleById(id).orElseThrow(()->new NotFound("Role not found"));
        CachedSystemConfig config=this.systemConfigService.getConfig();
        if (id.equals(config.customerRoleId())
                || id.equals(config.guestRoleId())) {
            throw new Confict("Cannot delete a default role. Change system configuration first.");
        }
        Long userid=JwtUtils.getIdUserLogin();
        User user=this.userRepository.findById(userid).orElseThrow(()->new NotFound("User not found"));
        Role userRole=user.getRoleEntity();
        if (userRole.getLevel()>=role.getLevel()){
            throw new Forbidden("You don't have permission to delete role at this level");
        }
        //this.roleRepository.unlinkRoleFromAllUsers(id);
        this.roleRepository.delete(role);

    }
    //replace role permission from FE
    public Role replace_role_permission(RolePermissionRequest rolePermissionRequest,Long id) throws NotFound,ExceptMessage{
        if (rolePermissionRequest.getPermissionIds().isEmpty()){
            throw new ExceptMessage("Permission is required");
        }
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
