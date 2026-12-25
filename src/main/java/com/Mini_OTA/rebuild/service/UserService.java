package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.config.SecurityConfig;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Users.*;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.domain.response.Users.ResUserPaginate;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.specification.UserSpecification;
import com.Mini_OTA.rebuild.util.HashUtils;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.UserCrud;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserService extends BaseCrudService<User, Long, ReqCreateUserDTO, ReqUpdateUserDTO, ResUser, ResUser>
        implements UserCrud {
    @Autowired
    private PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final HotelRepository hotelRepository;
    private final AuthCacheService authCacheService;
    public UserService(UserRepository userRepository, RoleRepository roleRepository, HotelRepository hotelRepository,
                       AuthCacheService authCacheService) {
        super(userRepository);
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.hotelRepository = hotelRepository;
        this.authCacheService = authCacheService;
    }

    @Override
    protected User getEntity(Long id) {
        return this.userRepository.findById(id).orElseThrow(() -> new ExceptMessage("Id isn't exist"));
    }

    @Override
    protected void validateCreate(ReqCreateUserDTO req) {
        if (this.userRepository.findByEmail(req.getEmail()).isPresent()) {
            throw new ExceptMessage("Email already exists");
        }
    }

    @Override
    protected User toEntity(ReqCreateUserDTO req) {
        Role defaultRole = this.find_default_role_for_update();
        User user = new User();
        user.setEmail(req.getEmail());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setFullName(req.getFullName());
        user.setPhone(req.getPhone());
        user.setUserName(req.getUsername());
        user.setRoleEntity(defaultRole);
        if (req.getHotelId() != null) {
            if (!callerHasAuthority("USER_CREATE")) {
                throw new Forbidden("You don't have permission to assign a hotel");
            }
            if (req.getHotelId() == 0L) {
                throw new ExceptMessage("Cannot assign the system hotel (id 0) to a user");
            }
            Hotel hotel = this.hotelRepository.findById(req.getHotelId())
                    .orElseThrow(() -> new ExceptMessage("Hotel not found"));
            user.setHotel(hotel);
        }
        return user;
    }

    @Override
    protected void validateUpdate(User user, ReqUpdateUserDTO req) {
        Long callerId = JwtUtils.getIdUserLogin();
        boolean isSelf = callerId != null && callerId.equals(user.getId());
        boolean hasUpdateAuthority = SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().anyMatch(a -> a.getAuthority().equals("USER_UPDATE_ALL"));
        if (!isSelf && !hasUpdateAuthority) {
            throw new Forbidden("Bạn không có quyền sửa hồ sơ người dùng này");
        }
    }

    @Override
    protected void updateEntity(User user, ReqUpdateUserDTO req) {
        applyUpdate(user, req);
    }

    private boolean applyUpdate(User user, ReqUpdateUserDTO req) {
        user.setEmail(req.getEmail());
        boolean passwordChanged = false;
        if (req.getPassword() != null && !req.getPassword().isBlank()) {
            passwordChanged = user.getPassword() == null || !passwordEncoder.matches(req.getPassword(), user.getPassword());
            if (passwordChanged) {
                user.setPassword(passwordEncoder.encode(req.getPassword()));
                user.incrementTokenVersion();
            }
        }
        user.setFullName(req.getFullName());
        user.setPhone(req.getPhone());
        user.setUserName(req.getUsername());
        return passwordChanged;
    }

    @Override
    @Transactional
    public ResUser update(Long id, ReqUpdateUserDTO req) {
        User user = getEntity(id);
        validateUpdate(user, req);
        boolean passwordChanged = applyUpdate(user, req);
        User saved = this.userRepository.save(user);
        if (passwordChanged) {
            this.authCacheService.evictUser(saved.getId());
        }
        return toUpdateResponse(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User user = getEntity(id);
        validateDelete(user);
        this.userRepository.deleteById(user.getId());
        afterDelete(user);
    }

    @Override
    protected void afterDelete(User user) {
        this.authCacheService.evictUser(user.getId());
    }

    @Override
    protected ResUser toWriteResponse(User user) {
        return toResUser(user);
    }

    @Override
    protected ResUser toReadResponse(User user) {
        return toResUser(user);
    }

    @Override
    public Page<ResUser> findAll(Pageable pageable) {
        throw new UnsupportedOperationException("UserService.findAll(Pageable) is not supported; use fetch_all() or searchUsers()");
    }

    private static ResUser toResUser(User user) {
        ResUser res = toUpdateResponse(user);
        res.setHotelId(user.getHotel() != null ? user.getHotel().getId() : null);
        res.setRoleId(user.getRoleEntity() != null ? user.getRoleEntity().getId() : null);
        res.setRoleName(user.getRoleEntity() != null ? user.getRoleEntity().getRoleName() : null);
        return res;
    }

    private static ResUser toUpdateResponse(User user) {
        ResUser res = new ResUser();
        res.setId(user.getId());
        res.setEmail(user.getEmail());
        res.setFullName(user.getFullName());
        res.setPhone(user.getPhone());
        res.setUsername(user.getUserName());
        res.setCreatedAt(user.getCreatedAt());
        res.setUpdatedAt(user.getUpdatedAt());
        res.setCreatedBy(user.getCreatedBy());
        res.setUpdatedBy(user.getUpdatedBy());
        return res;
    }

    public User findByRefreshTokenAndEmail(String ref, String email) {
        Optional<User> user_Optional = this.userRepository.findByRefreshTokenAndEmail(HashUtils.sha256Hex(ref), email);

        return (user_Optional.isPresent()) ? user_Optional.get() : null;
    }
    @Transactional(rollbackFor = Exception.class)
    public void logout(String email) throws ExceptMessage {
        User user = email == null ? null : this.userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            throw new ExceptMessage("User not found");
        }
        if (user.getRefreshToken() == null) {
            throw new ExceptMessage("You are already logout");
        }
        Long userId = user.getId();
        this.userRepository.logoutAndIncrementTokenVersion(userId);
        this.authCacheService.evictUser(userId);
    }
    public User save_user(User user) {
        return this.userRepository.save(user);
    }
    @Transactional
    public User create_user_default_role(User user) {
        user.setRoleEntity(this.find_default_role_for_update());
        return this.userRepository.save(user);
    }
    private boolean callerHasAuthority(String authority) {
        org.springframework.security.core.Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> authority.equals(a.getAuthority()));
    }
    private Role find_default_role_for_update() {
        return this.roleRepository.findDefaultForUpdate()
                .orElseThrow(() -> new Confict("No default role is configured"));
    }
    public User save_user_Provider(User user) {
        return this.userRepository.save(user);
    }
    public User getUser_by_email(String name) {
        Optional<User> user = this.userRepository.findByEmail(name);
        if (user.isPresent()) {
            return user.get();
        }
        return null;
    }


    public Optional<User> findByEmail(String email){

        return this.userRepository.findByEmail(email);
    }
    public Optional<User> findByEmailWithPermissions(String email) {
        return this.userRepository.findByEmailGetPermission(email);
    }
    
    @Override
    public User fetch_id_all(Long id) throws ExceptMessage{
        return getEntity(id);
    }

    @Override
    public List<String> getEmailDomains() {
        return this.userRepository.findDistinctEmailDomains();
    }



    @Override
    public ResUserPaginate fetch_all(Specification<User> specification, Pageable pageable){
        int current = (pageable.getPageNumber()) + 1;
        int pageSize = pageable.getPageSize();
        Page<User> page = this.userRepository.findAll(specification, pageable);
        ResUserPaginate resUserPaginate=new ResUserPaginate();
        Meta metaGet=new Meta();
        metaGet.setCurrent(current);
        metaGet.setPageSize(pageSize);
        metaGet.setTotal(page.getTotalElements());
        metaGet.setTotalPages(page.getTotalPages());
        List<ResUser> resUserList= new ArrayList<>();
        page.getContent().forEach(t -> resUserList.add(toResUser(t)));
        resUserPaginate.setMeta(metaGet);
        resUserPaginate.setResult(resUserList);

        return resUserPaginate;
    }
    @Override
    public ResUserPaginate searchUsers(UserSearchRequest req, Pageable pageable) {
        Long callerId = JwtUtils.getIdUserLogin();
        User caller = this.userRepository.updateUserALL(callerId)
                .orElseThrow(() -> new NotFound("User not found"));

        Role callerRole = caller.getRoleEntity();
        Integer level_user = callerRole != null ? callerRole.getLevel() : 0;

        if (req.getRoleId() != null) {
            this.roleRepository.findById(req.getRoleId()).ifPresent(r -> {
                if (r.getLevel() <= level_user) {
                    throw new Forbidden("You don't have permission to view users of this role");
                }
            });
        }

        int current = pageable.getPageNumber() + 1;
        int pageSize = pageable.getPageSize();
        Page<User> page = this.userRepository.findAll(UserSpecification.search(req, level_user), pageable);

        ResUserPaginate resUserPaginate = new ResUserPaginate();
        Meta metaGet = new Meta();
        metaGet.setCurrent(current);
        metaGet.setPageSize(pageSize);
        metaGet.setTotal(page.getTotalElements());
        metaGet.setTotalPages(page.getTotalPages());

        List<ResUser> resUserList = new ArrayList<>();
        page.getContent().forEach(t -> resUserList.add(toResUser(t)));
        resUserPaginate.setMeta(metaGet);
        resUserPaginate.setResult(resUserList);

        return resUserPaginate;
    }
    @Override
    public User update_own(ReqUpdateMeLocal reqUpdateMeLocal) throws NotFound,ExceptMessage{
        Long id= JwtUtils.getIdUserLogin();
        String password=reqUpdateMeLocal.getPassword();
        Optional<User> optionalUser=this.userRepository.findById(id);
        if (optionalUser.isPresent()){
            User user=optionalUser.get();
            boolean matched = passwordEncoder.matches(
                    password,
                    user.getPassword());
            if (!matched) {
                throw new ExceptMessage("Password is incorrect");
            }
            boolean noChanges =
                    (reqUpdateMeLocal.getFullName() == null
                            || reqUpdateMeLocal.getFullName().isBlank()
                            || Objects.equals(reqUpdateMeLocal.getFullName(), user.getFullName()))
                            &&
                            (reqUpdateMeLocal.getUsername() == null
                                    || reqUpdateMeLocal.getUsername().isBlank()
                                    || Objects.equals(reqUpdateMeLocal.getUsername(), user.getUserName()))
                            &&
                            (reqUpdateMeLocal.getEmail() == null
                                    || reqUpdateMeLocal.getEmail().isBlank()
                                    || Objects.equals(reqUpdateMeLocal.getEmail(), user.getEmail()))
                            &&
                            (reqUpdateMeLocal.getPhone() == null
                                    || reqUpdateMeLocal.getPhone().isBlank()
                                    || Objects.equals(reqUpdateMeLocal.getPhone(), user.getPhone()));
            if (noChanges) {
                throw new ExceptMessage("No changes detected");
            }
            if (reqUpdateMeLocal.getEmail() != null && !reqUpdateMeLocal.getEmail().isBlank()) {
                user.setEmail(reqUpdateMeLocal.getEmail());
            }
            if (reqUpdateMeLocal.getFullName() != null && !reqUpdateMeLocal.getFullName().isBlank()) {
                user.setFullName(reqUpdateMeLocal.getFullName());
            }
            if (reqUpdateMeLocal.getPhone() != null && !reqUpdateMeLocal.getPhone().isBlank()) {
                user.setPhone(reqUpdateMeLocal.getPhone());
            }
            if (reqUpdateMeLocal.getUsername() != null && !reqUpdateMeLocal.getUsername().isBlank()) {
                user.setUserName(reqUpdateMeLocal.getUsername());
            }
            return this.userRepository.save(user);
        }
        throw new NotFound("User not found");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResUser update_All(Long userId, ReqUpdateAllLocalDTO req) throws NotFound, Forbidden, ExceptMessage {
        User targetUser = this.userRepository.updateUserALL(userId)
                .orElseThrow(() -> new NotFound("User not found"));

        Long callerId = JwtUtils.getIdUserLogin();
        User caller = this.userRepository.updateUserALL(callerId)
                .orElseThrow(() -> new NotFound("User not found"));

        boolean isSelf = callerId.equals(targetUser.getId());
        int callerLevel = caller.getRoleEntity() != null ? caller.getRoleEntity().getLevel() : 0;
        int targetLevel = targetUser.getRoleEntity() != null ? targetUser.getRoleEntity().getLevel() : Integer.MAX_VALUE;
        if (isSelf || targetLevel <= callerLevel) {
            throw new Forbidden("You don't have permission to update this user");
        }

        boolean emailUnchanged = req.getEmail() == null || req.getEmail().isBlank()
                || Objects.equals(req.getEmail(), targetUser.getEmail());
        boolean phoneUnchanged = req.getPhone() == null || req.getPhone().isBlank()
                || Objects.equals(req.getPhone(), targetUser.getPhone());
        boolean fullNameUnchanged = req.getFullName() == null || req.getFullName().isBlank()
                || Objects.equals(req.getFullName(), targetUser.getFullName());
        boolean usernameUnchanged = req.getUsername() == null || req.getUsername().isBlank()
                || Objects.equals(req.getUsername(), targetUser.getUserName());
        boolean passwordUnchanged = req.getPassword() == null || req.getPassword().isBlank()
                || (targetUser.getPassword() != null && passwordEncoder.matches(req.getPassword(), targetUser.getPassword()));
        boolean hotelUnchanged = req.getHotelId() == null
                || (targetUser.getHotel() != null && req.getHotelId().equals(targetUser.getHotel().getId()));
        boolean roleUnchanged = req.getRoleId() == null
                || (targetUser.getRoleEntity() != null && req.getRoleId().equals(targetUser.getRoleEntity().getId()));
        if (emailUnchanged && phoneUnchanged && fullNameUnchanged && usernameUnchanged && passwordUnchanged
                && hotelUnchanged && roleUnchanged) {
            throw new ExceptMessage("Nothing change");
        }

        if (req.getEmail() != null && !req.getEmail().isBlank()) {
            targetUser.setEmail(req.getEmail());
        }
        if (req.getPassword() != null && !req.getPassword().isBlank()) {
            targetUser.setPassword(passwordEncoder.encode(req.getPassword()));
        }
        if (req.getPhone() != null && !req.getPhone().isBlank()) {
            targetUser.setPhone(req.getPhone());
        }
        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            targetUser.setFullName(req.getFullName());
        }
        if (req.getUsername() != null && !req.getUsername().isBlank()) {
            targetUser.setUserName(req.getUsername());
        }
        if (req.getHotelId() != null) {
            if (req.getHotelId() == 0L) {
                throw new ExceptMessage("Cannot assign the system hotel (id 0) to a user");
            }
            Hotel hotel = this.hotelRepository.findById(req.getHotelId())
                    .orElseThrow(() -> new ExceptMessage("Hotel not found"));
            targetUser.setHotel(hotel);
        }
        if (req.getRoleId() != null) {
            Role role = this.roleRepository.findById(req.getRoleId())
                    .orElseThrow(() -> new ExceptMessage("Role not found"));
            if (role.getLevel() <= callerLevel) {
                throw new Forbidden("You cannot assign an equal or higher role level");
            }
            targetUser.setRoleEntity(role);
        }

        boolean revokeTokens = !passwordUnchanged || !hotelUnchanged || !roleUnchanged;
        if (revokeTokens) {
            targetUser.incrementTokenVersion();
        }
        User saved = this.userRepository.save(targetUser);
        if (req.getRoleId() != null || revokeTokens) {
            this.authCacheService.evictUser(saved.getId());
        }
        return toResUser(saved);
    }

    @Override
    @Transactional
    public void require_password_change(ReqPasswordChangeRequirementDTO req) throws NotFound, Forbidden {
        Set<Long> userIds = new HashSet<>(req.getUserIds());
        List<User> targets = this.userRepository.findAllWithRoleByIdIn(userIds);
        if (targets.size() != userIds.size()) {
            Set<Long> foundIds = targets.stream().map(User::getId).collect(Collectors.toSet());
            List<String> errors = userIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .map(id -> "User not found: " + id)
                    .toList();
            throw new NotFound(errors);
        }

        Long callerId = JwtUtils.getIdUserLogin();
        User caller = this.userRepository.updateUserALL(callerId)
                .orElseThrow(() -> new NotFound("User not found"));
        int callerLevel = caller.getRoleEntity() != null ? caller.getRoleEntity().getLevel() : 0;
        for (User target : targets) {
            int targetLevel = target.getRoleEntity() != null ? target.getRoleEntity().getLevel() : Integer.MAX_VALUE;
            if (targetLevel <= callerLevel) {
                throw new Forbidden("You don't have permission to require a password change for user " + target.getId());
            }
        }

        targets.forEach(target -> {
            target.setRequirePasswordChange(true);
            target.incrementTokenVersion();
        });
        this.userRepository.saveAll(targets);
        this.authCacheService.evictUsers(userIds);
    }
}

