package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Role.RoleCreateRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RolePermissionRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RoleUpdateRequest;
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
    private final AuthCacheService authCacheService;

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
    //get all role — only the roles below the caller's level (level > caller level)
    public List<Role> get_all_role() throws NotFound,Forbidden{
        Role callerRole=this.caller_role();
        return this.roleRepository.findAllRolesBelowLevel(callerRole.getLevel());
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
    // Users of the deleted role are moved to the current default role first
    // (one bulk UPDATE), then the role is deleted — all in one transaction, so
    // no user is ever left pointing at a missing role. Lock order matches
    // set_default_role / UserService.create_user: default row first, then the
    // role being deleted.
    @Transactional
    public void delete_role(Long id) throws NotFound{
        Optional<Role> currentDefault=this.roleRepository.findDefaultForUpdate();
        Role role=this.roleRepository.findByIdForUpdate(id).orElseThrow(()->new NotFound("Role not found"));

        Role userRole=this.caller_role();
        if (userRole.getLevel()>=role.getLevel()){
            throw new Forbidden("You don't have permission to delete role at this level");
        }
        if (Boolean.TRUE.equals(role.getIsDefault())){
            throw new Confict("Cannot delete the default role. Set another role as default first.");
        }
        Role defaultRole=currentDefault.orElseThrow(
                ()->new Confict("No default role is configured. Set a default role before deleting roles."));
        // Reassigning to the default must never grant more access than the
        // deleted role had: smaller level = more privilege, and the default's
        // permissions must be a subset of the deleted role's permissions.
        if (defaultRole.getLevel()<role.getLevel()){
            throw new Confict("Cannot delete role: the default role has a higher privilege level than this role");
        }
        if (!permission_ids(role).containsAll(permission_ids(defaultRole))){
            throw new Confict("Cannot delete role: the default role grants permissions this role does not have");
        }
        // Ids first: after the bulk UPDATE these users no longer point at this role.
        List<Long> movedUserIds=this.userRepository.findIdsByRole(role);
        // Their role changes (event #8 applied in bulk): revoke their tokens too.
        this.userRepository.incrementTokenVersionByRole(role.getId());
        this.userRepository.reassignRole(role,defaultRole);
        this.roleRepository.delete(role);
        // Evicted after commit: cached auth:user still holds the deleted roleId.
        this.authCacheService.evictUsers(movedUserIds);
        this.authCacheService.evictRole(id);

    }
    //set default role
    // Lock the current default first, then the target (same order as
    // delete_role / UserService.create_user). The old default is cleared and
    // flushed BEFORE the target is flagged, so the unique "only_one_default"
    // index never sees two defaults at once.
    @Transactional
    public Role set_default_role(Long roleId) throws NotFound,Forbidden{
        Role callerRole=this.caller_role();
        Optional<Role> currentDefault=this.roleRepository.findDefaultForUpdate();
        Role target=this.roleRepository.findByIdForUpdate(roleId).orElseThrow(()->new NotFound("Role not found"));
        if (target.getLevel()<=callerRole.getLevel()){
            throw new Forbidden("You don't have permission to set a role at this level as default");
        }
        if (currentDefault.isPresent() && currentDefault.get().getId().equals(target.getId())){
            return target;
        }
        if (currentDefault.isPresent()){
            Role oldDefault=currentDefault.get();
            oldDefault.setIsDefault(false);
            this.roleRepository.saveAndFlush(oldDefault);
        }
        target.setIsDefault(true);
        return this.roleRepository.save(target);
    }
    private Role caller_role() throws NotFound,Forbidden{
        Long userid=JwtUtils.getIdUserLogin();
        User user=this.userRepository.findById(userid).orElseThrow(()->new NotFound("User not found"));
        Role userRole=user.getRoleEntity();
        if (userRole==null){
            throw new Forbidden("You don't have a role");
        }
        return userRole;
    }
    private Set<Long> permission_ids(Role role){
        if (role.getPermissions()==null){
            return Set.of();
        }
        return role.getPermissions().stream().map(Permission::getId).collect(Collectors.toSet());
    }
    //replace role permission from FE
    // Event #11: every user holding this role gets token_version+1 (their tokens are revoked) and their
    // auth:user entries plus auth:role:{id} are evicted after commit.
    @Transactional(rollbackOn = Exception.class)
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
        Role saved=this.roleRepository.save(role);
        List<Long> affectedUserIds=this.userRepository.findIdsByRole(saved);
        this.userRepository.incrementTokenVersionByRole(saved.getId());
        this.authCacheService.evictUsers(affectedUserIds);
        this.authCacheService.evictRole(id);
        return saved;
    }
}
