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
import com.Mini_OTA.rebuild.error.exception.BadRequestException;
import com.Mini_OTA.rebuild.error.exception.ForbiddenException;
import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.RoleCrud;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RoleService extends BaseCrudService<Role, Long, RoleCreateRequest, RoleUpdateRequest, Role, Role>
        implements RoleCrud {
    private final RoleRepository roleRepository;
    private final PermissionsRepository permissionsRepository;
    private final UserRepository userRepository;
    private final AuthCacheService authCacheService;

    public RoleService(RoleRepository roleRepository, PermissionsRepository permissionsRepository,
                       UserRepository userRepository, AuthCacheService authCacheService) {
        super(roleRepository);
        this.roleRepository = roleRepository;
        this.permissionsRepository = permissionsRepository;
        this.userRepository = userRepository;
        this.authCacheService = authCacheService;
    }

    // ===================== BaseCrudService hooks =====================
    // POST   /roles           -> create   (inherited)
    // PATCH  /roles/{roleId}  -> update   (inherited; partial update)
    // GET    /roles/{roleId}  -> findById (inherited)
    // DELETE /roles/{roleId}  -> delete   (OVERRIDDEN: lock order)

    // Fetches the permissions too.
    @Override
    protected Role getEntity(Long id) {
        return this.roleRepository.findRoleById(id).orElseThrow(() -> new ResourceNotFoundException("Role not found"));
    }

    // Duplicate name -> 400 (not 409); caller level >= requested level -> 403; empty permissions -> 400.
    @Override
    protected void validateCreate(RoleCreateRequest req) {
        if (this.roleRepository.existsByRoleName(req.getRoleName())) {
            throw new BadRequestException("Role name already exists");
        }
        Long id = JwtUtils.getIdUserLogin();
        Integer levelUser = this.roleRepository.findRoleLevel(id);
        if (levelUser >= req.getLevel()) {
            throw new ForbiddenException("You don't have permission to create role at this level");
        }
        if (req.getPermissionIds().isEmpty()) {
            throw new BadRequestException("Permission is required");
        }
    }

    // Unknown permission id -> 404 (resolved here so permissions are loaded once).
    @Override
    protected Role toEntity(RoleCreateRequest req) {
        Set<Permission> permissionSet = Set.copyOf(this.permissionsRepository.findAllById(req.getPermissionIds()));
        Set<Long> permissionIdSet = permissionSet.stream().map(Permission::getId).collect(Collectors.toSet());
        if (!permissionIdSet.containsAll(req.getPermissionIds())) {
            throw new ResourceNotFoundException("Permission not found");
        }
        Role role = new Role();
        role.setRoleName(req.getRoleName());
        role.setPermissions(permissionSet);
        role.setDescription(req.getDescription());
        role.setLevel(req.getLevel());
        return role;
    }

    // Caller level >= role's current level -> 403; new level <= caller level -> 403.
    @Override
    protected void validateUpdate(Role role, RoleUpdateRequest req) {
        Long userId = JwtUtils.getIdUserLogin();
        User user = this.userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        // User↔Role là ManyToOne (1 user 1 role).
        Role callerRole = user.getRoleEntity();
        Integer levelUser = callerRole != null ? callerRole.getLevel() : 0;
        if (levelUser >= role.getLevel()) {
            throw new ForbiddenException("You don't have permission to update role at this level");
        }
        if (req.getLevel() != null && req.getLevel() <= levelUser) {
            throw new ForbiddenException("You cannot assign an equal or higher role level");
        }
    }

    // PATCH: only non-null fields (permissions have their own endpoint).
    @Override
    protected void updateEntity(Role role, RoleUpdateRequest req) {
        if (req.getLevel() != null) {
            role.setLevel(req.getLevel());
        }
        if (req.getDescription() != null) {
            role.setDescription(req.getDescription());
        }
        if (req.getActive() != null) {
            role.setActive(req.getActive());
        }
    }

    @Override
    protected Role toWriteResponse(Role role) {
        return role;
    }

    @Override
    protected Role toReadResponse(Role role) {
        return role;
    }

    // The list must be filtered by the caller's level — use get_all_role().
    @Override
    public Page<Role> findAll(Pageable pageable) {
        throw new UnsupportedOperationException("RoleService.findAll(Pageable) is not supported; use get_all_role()");
    }

    //get all role — only the roles below the caller's level (level > caller level)
    @Override
    public List<Role> get_all_role() throws NotFound,Forbidden{
        Role callerRole=this.caller_role();
        return this.roleRepository.findAllRolesBelowLevel(callerRole.getLevel());
    }
    //detele role
    // Users of the deleted role are moved to the current default role first
    // (one bulk UPDATE), then the role is deleted — all in one transaction, so
    // no user is ever left pointing at a missing role. Lock order matches
    // set_default_role / UserService.create_user: default row first, then the
    // role being deleted.
    // OVERRIDES the template: the inherited getEntity() would lock the role BEFORE the default
    // row, i.e. in the wrong order (deadlock risk with set_default_role / create user).
    @Override
    @Transactional
    public void delete(Long id) throws NotFound{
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
    @Override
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
    @Override
    @Transactional(rollbackFor = Exception.class)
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
