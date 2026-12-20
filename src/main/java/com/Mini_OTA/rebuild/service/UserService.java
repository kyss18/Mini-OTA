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
import jakarta.transaction.Transactional;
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
public class UserService {
    @Autowired
    private PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final HotelRepository hotelRepository;
    private final AuthCacheService authCacheService;
    public UserService(UserRepository userRepository, RoleRepository roleRepository, HotelRepository hotelRepository,
                       AuthCacheService authCacheService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.hotelRepository = hotelRepository;
        this.authCacheService = authCacheService;
    }
    @Transactional
    public ResUser create_user(ReqCreateUserDTO req) throws ExceptMessage{
        Optional<User> optionalUser=this.userRepository.findByEmail(req.getEmail());
        if (optionalUser.isPresent()){
            throw new ExceptMessage("Email already exists");
        }
        // Role is always the current default, chosen on the server — the
        // request has no role field. Locked (FOR UPDATE) so a concurrent
        // set-default / delete-role cannot change it under us. No default ->
        // fail before anything is written.
        Role defaultRole=this.find_default_role_for_update();
        User user=new User();
        user.setEmail(req.getEmail());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setFullName(req.getFullName());
        user.setPhone(req.getPhone());
    user.setUserName(req.getUsername());
        user.setRoleEntity(defaultRole);
        if (req.getHotelId() != null) {
            // POST /users is public (sign-up), so anyone could send hotelId and
            // join any hotel. Only a caller holding USER_CREATE (admin) may
            // put the new user in a hotel.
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
        User save_user= this.userRepository.save(user);
        ResUser resUserCreate=new ResUser();
        // Bug thật vừa vấp: thiếu dòng này — resUserCreate.setId() chưa từng
        // được gọi ở đây, nên response tạo user luôn trả id: null dù DB đã
        // lưu đúng. FE cần id thật ngay sau khi tạo (vd. để gán role tiếp
        // theo mà không phải load lại danh sách).
        resUserCreate.setId(save_user.getId());
        resUserCreate.setEmail(save_user.getEmail());
        resUserCreate.setFullName(save_user.getFullName());
        resUserCreate.setPhone(save_user.getPhone());
        resUserCreate.setUsername(save_user.getUserName());
        resUserCreate.setCreatedAt(save_user.getCreatedAt());
        resUserCreate.setUpdatedAt(save_user.getUpdatedAt());
        resUserCreate.setCreatedBy(save_user.getCreatedBy());
        resUserCreate.setUpdatedBy(save_user.getUpdatedBy());
        resUserCreate.setHotelId(save_user.getHotel() != null ? save_user.getHotel().getId() : null);
        resUserCreate.setRoleId(save_user.getRoleEntity() != null ? save_user.getRoleEntity().getId() : null);
        resUserCreate.setRoleName(save_user.getRoleEntity() != null ? save_user.getRoleEntity().getRoleName() : null);
        return resUserCreate;
    }
    // Refresh token is stored as its SHA-256 hash (see AuthService.save_ref)
    // — hash the incoming token the same way before querying.
    public User findByRefreshTokenAndEmail(String ref, String email) {
        Optional<User> user_Optional = this.userRepository.findByRefreshTokenAndEmail(HashUtils.sha256Hex(ref), email);

        return (user_Optional.isPresent()) ? user_Optional.get() : null;
    }
    // Event #7 (POST /auth/logout): clear the stored refresh token and bump token_version, which revokes
    // every access/refresh token of this user on every device.
    @Transactional(rollbackOn = Exception.class)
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
    // Get user by email
    public User save_user(User user) {
        return this.userRepository.save(user);
    }
    // Create a NEW user (guest, social sign-up) with the current default role,
    // assigned here on the server. Any role already set on the entity is
    // overwritten. No default -> Confict, nothing saved.
    @Transactional
    public User create_user_default_role(User user) {
        user.setRoleEntity(this.find_default_role_for_update());
        return this.userRepository.save(user);
    }
    // Authorities of the current request (role permissions, from the Bearer
    // token). Anonymous / no token -> false.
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
    // Cho GET /auth/me — findByEmailGetPermission đã LEFT JOIN FETCH cả
    // u.roles lẫn roles.permissions trong 1 query, tránh
    // LazyInitializationException khi serialize Set<Role> ra JSON (đã tự vấp
    // lỗi này với endpoint khác trong lúc làm feature hotelId, xem
    // StartupRunner.seedRoles).
    public Optional<User> findByEmailWithPermissions(String email) {
        return this.userRepository.findByEmailGetPermission(email);
    }
    
    public ResUser fetch_id(Long id) throws ExceptMessage{
        Optional<User> optionalUser=this.userRepository.findById(id);
        if (optionalUser.isPresent()){

            ResUser resUserCreate=new ResUser();
            resUserCreate.setId(optionalUser.get().getId());
            resUserCreate.setEmail(optionalUser.get().getEmail());
            resUserCreate.setFullName(optionalUser.get().getFullName());
            resUserCreate.setPhone(optionalUser.get().getPhone());
            resUserCreate.setUsername(optionalUser.get().getUserName());
            resUserCreate.setCreatedAt(optionalUser.get().getCreatedAt());
            resUserCreate.setUpdatedAt(optionalUser.get().getUpdatedAt());
            resUserCreate.setCreatedBy(optionalUser.get().getCreatedBy());
            resUserCreate.setUpdatedBy(optionalUser.get().getUpdatedBy());
            Hotel hotel = optionalUser.get().getHotel();
            resUserCreate.setHotelId(hotel != null ? hotel.getId() : null);
            Role role = optionalUser.get().getRoleEntity();
            resUserCreate.setRoleId(role != null ? role.getId() : null);
            resUserCreate.setRoleName(role != null ? role.getRoleName() : null);
            return resUserCreate;
        }
        throw new ExceptMessage("Id isn't exist");
    }
    public User fetch_id_all(Long id) throws ExceptMessage{
        Optional<User> optionalUser=this.userRepository.findById(id);
        if (optionalUser.isPresent()){


            return optionalUser.get();
        }
        throw new ExceptMessage("Id isn't exist");
    }

    // Admin filter dropdown: distinct, lowercased, trimmed email domains sorted A-Z.
    public List<String> getEmailDomains() {
        return this.userRepository.findDistinctEmailDomains();
    }



    @Transactional
    public void delete(Long id) throws ExceptMessage{
        Optional<User> optionalUser=this.userRepository.findById(id);
        if (optionalUser.isPresent()){

            this.userRepository.deleteById(id);
            this.authCacheService.evictUser(id);
        }
        else {
            throw new ExceptMessage("Id isn't exist");
        }
    }

    // PUT /users/me/oauth and PUT /users/me/password. A real password change (event #5) bumps
    // token_version: every existing token of this user is revoked. Name/phone/email edits do not.
    @Transactional(rollbackOn = Exception.class)
    public ResUser update(ReqUpdateUserDTO req) throws ExceptMessage{
        Optional<User> optionalUser= this.userRepository.findById(req.getId());
        if (optionalUser.isPresent()){
            User user=optionalUser.get();

            // Tự sửa hồ sơ mình (khách thường, không có quyền USER_UPDATE_ALL)
            // hay admin/staff có quyền USER_UPDATE_ALL sửa user bất kỳ — xem
            // UserController.update. Không tin req.getId() nữa mà đối chiếu id
            // thật lấy từ JWT của người đang gọi, tránh 1 khách gửi id người
            // khác rồi tự nhận là "sửa hồ sơ mình".
            //
            // Bug thật vừa vấp (cùng gốc với UserController.addRole): permission
            // check ở đây so với chuỗi "USER_UPDATE" — permission này KHÔNG TỒN
            // TẠI trong catalog thật (chỉ có USER_UPDATE_OWN/USER_UPDATE_ALL),
            // nên hasUpdateAuthority luôn false, kể cả với admin@gmail.com —
            // nhánh "admin sửa user khác" qua endpoint legacy này (updateOauth/
            // updatePassword) không bao giờ hoạt động được. Đổi sang đúng tên
            // permission thật, khớp UserService.update_All.
            Long callerId = JwtUtils.getIdUserLogin();
            boolean isSelf = callerId != null && callerId.equals(user.getId());
            boolean hasUpdateAuthority = SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                    .stream().anyMatch(a -> a.getAuthority().equals("USER_UPDATE_ALL"));
            if (!isSelf && !hasUpdateAuthority){
                throw new Forbidden("Bạn không có quyền sửa hồ sơ người dùng này");
            }

            user.setEmail(req.getEmail());
            // Bug thật đã xác nhận: trước đây ghi thẳng req.getPassword() không
            // hash lại — nếu FE lỡ gửi rỗng thì mật khẩu bị GHI ĐÈ bằng chuỗi
            // rỗng, tài khoản không đăng nhập lại được nữa. Giờ: trống/null thì
            // GIỮ NGUYÊN mật khẩu cũ, có nhập thì hash đúng chuẩn rồi mới lưu.
            boolean passwordChanged = false;
            if (req.getPassword() != null && !req.getPassword().isBlank()) {
                // Same password re-sent -> not a change: keep the stored hash, no revocation.
                passwordChanged = user.getPassword() == null || !passwordEncoder.matches(req.getPassword(), user.getPassword());
                if (passwordChanged) {
                    user.setPassword(passwordEncoder.encode(req.getPassword()));
                    user.incrementTokenVersion();
                }
            }
            user.setFullName(req.getFullName());
            user.setPhone(req.getPhone());
            user.setUserName(req.getUsername());
            User save_user= this.userRepository.save(user);
            if (passwordChanged) {
                this.authCacheService.evictUser(save_user.getId());
            }
            ResUser resUserUpdate=new ResUser();
            resUserUpdate.setCreatedAt(save_user.getCreatedAt());
            resUserUpdate.setUpdatedAt(save_user.getUpdatedAt());
            resUserUpdate.setCreatedBy(save_user.getCreatedBy());
            resUserUpdate.setUpdatedBy(save_user.getUpdatedBy());
            resUserUpdate.setId(save_user.getId());
            resUserUpdate.setEmail(save_user.getEmail());
            resUserUpdate.setFullName(save_user.getFullName());
            resUserUpdate.setPhone(save_user.getPhone());
            resUserUpdate.setUsername(save_user.getUserName());
            return resUserUpdate;
        }
        throw new ExceptMessage("Id isn't exist");
    }
    //@Cacheable(value = "users_paginate", key = "#id")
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
        page.getContent().stream().forEach(t -> {
            ResUser resUser=new ResUser();
            resUser.setEmail(t.getEmail());
            resUser.setId(t.getId());
            resUser.setFullName(t.getFullName());
            resUser.setPhone(t.getPhone());
            resUser.setUsername(t.getUserName());
            resUser.setCreatedAt(t.getCreatedAt());
            resUser.setUpdatedAt(t.getUpdatedAt());
            resUser.setCreatedBy(t.getCreatedBy());
            resUser.setUpdatedBy(t.getUpdatedBy());
            // Thiếu field này thì admin lưu hotelId xong (create_user/update_All)
            // quay lại trang danh sách vẫn thấy cột "Khách sạn" trống — tưởng
            // chưa lưu được dù DB đã đúng. User.hotel là FetchType.LAZY nhưng
            // fetch_all chạy trong request HTTP bình thường (có Hibernate
            // session mở sẵn, khác StartupRunner) nên load lazy ở đây an toàn.
            resUser.setHotelId(t.getHotel() != null ? t.getHotel().getId() : null);
            // Vai trò THẬT — cho trang Quản lý user hiển thị cột "Vai trò" theo yêu cầu.
            resUser.setRoleId(t.getRoleEntity() != null ? t.getRoleEntity().getId() : null);
            resUser.setRoleName(t.getRoleEntity() != null ? t.getRoleEntity().getRoleName() : null);
            resUserList.add(resUser);
        });
        resUserPaginate.setMeta(metaGet);
        resUserPaginate.setResult(resUserList);

        return resUserPaginate;
    }
    // GET /api/v1/admin/users — UserController.searchUsers. Same visibility
    // rule as before (only users whose role.level > caller's level, role-less
    // users hidden) with the optional emailName/emailDomain/roleId filters
    // AND-ed on top (UserSpecification.search). Filtering happens in the
    // query, before pagination/sorting.
    public ResUserPaginate searchUsers(UserSearchRequest req, Pageable pageable) {
        Long callerId = JwtUtils.getIdUserLogin();
        User caller = this.userRepository.updateUserALL(callerId)
                .orElseThrow(() -> new NotFound("User not found"));

        // User↔Role giờ là ManyToOne thật — không còn Set<Role> để .min() nữa.
        Role callerRole = caller.getRoleEntity();
        Integer level_user = callerRole != null ? callerRole.getLevel() : 0;

        // roleId filter must point at a role BELOW the caller (level > caller
        // level). A role at or above the caller is rejected with 403 instead of
        // silently returning an empty page. Unknown roleId -> still empty 200.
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
        page.getContent().forEach(t -> {
            ResUser resUser = new ResUser();
            resUser.setId(t.getId());
            resUser.setEmail(t.getEmail());
            resUser.setFullName(t.getFullName());
            resUser.setPhone(t.getPhone());
            resUser.setUsername(t.getUserName());
            resUser.setCreatedAt(t.getCreatedAt());
            resUser.setUpdatedAt(t.getUpdatedAt());
            resUser.setCreatedBy(t.getCreatedBy());
            resUser.setUpdatedBy(t.getUpdatedBy());
            resUser.setHotelId(t.getHotel() != null ? t.getHotel().getId() : null);
            resUser.setRoleId(t.getRoleEntity() != null ? t.getRoleEntity().getId() : null);
            resUser.setRoleName(t.getRoleEntity() != null ? t.getRoleEntity().getRoleName() : null);
            resUserList.add(resUser);
        });
        resUserPaginate.setMeta(metaGet);
        resUserPaginate.setResult(resUserList);

        return resUserPaginate;
    }
    //User update own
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
            // Bug thật vừa sửa: trước đây set thẳng bất kể rỗng hay không —
            // dù "noChanges" ở trên coi field rỗng là "không đổi", code cũ vẫn
            // GHI ĐÈ field đó bằng chuỗi rỗng ngay sau đó (mâu thuẫn với chính
            // logic vừa kiểm tra). Giờ: rỗng/null thì thật sự giữ nguyên giá
            // trị cũ, chỉ field không rỗng mới được cập nhật.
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

    // Admin/staff (USER_UPDATE_ALL) editing another user's profile —
    // UserController.updateAll. Steps: 1) both users must exist, 2) caller
    // may not touch themself or anyone at/above their own role rank, 3) the
    // request must actually change something, 4) apply only the fields sent.
    // Bumps token_version (revokes the target's tokens) when the password, hotel (event #10) or role
    // (event #8) really changes; email/phone/name edits alone do not.
    @Transactional(rollbackOn = Exception.class)
    public ResUser update_All(Long userId, ReqUpdateAllLocalDTO req) throws NotFound, Forbidden, ExceptMessage {
        // 1) Target + caller must exist. Reuses updateUserALL (JOIN FETCH
        // u.roles) for both — same query searchUsers already uses —
        // so the role level check below doesn't trigger a second lazy load.
        User targetUser = this.userRepository.updateUserALL(userId)
                .orElseThrow(() -> new NotFound("User not found"));

        Long callerId = JwtUtils.getIdUserLogin();
        User caller = this.userRepository.updateUserALL(callerId)
                .orElseThrow(() -> new NotFound("User not found"));

        // 2) Never yourself, never someone at your level or higher (smaller
        // level number = higher rank — same convention as searchUsers
        // / RoleService). Effective level = the lowest (= strongest) role a
        // user holds.
        //
        // Bug thật vừa vấp: targetLevel dùng .orElse(0) cho user KHÔNG có role
        // nào (mọi customer thường — customer không bao giờ được gán Role,
        // xem StartupRunner) — 0 lại là "hạng mạnh nhất" theo quy ước này
        // (ROLE_ADMIN=1), nên plain customer vô tình bị coi là mạnh HƠN cả
        // admin, khiến targetLevel(0) <= callerLevel(1) luôn đúng -> admin
        // KHÔNG BAO GIỜ sửa được bất kỳ customer nào (tự test: PUT
        // /admin/users/{id} bằng admin@gmail.com nhắm vào 1 customer thường,
        // luôn nhận Forbidden dù đúng quyền). Role.level thật ra luôn >= 1
        // (RoleCreateRequest/@Min(1)) nên "không có role nào" phải là hạng
        // YẾU NHẤT (Integer.MAX_VALUE), không phải mạnh nhất — sửa lại default
        // của targetLevel cho đúng chiều; callerLevel giữ nguyên vì caller đã
        // được @PreAuthorize("USER_UPDATE_ALL") lọc nên luôn có role thật.
        // User↔Role giờ là ManyToOne thật — không còn Set<Role> để .min() nữa.
        boolean isSelf = callerId.equals(targetUser.getId());
        int callerLevel = caller.getRoleEntity() != null ? caller.getRoleEntity().getLevel() : 0;
        int targetLevel = targetUser.getRoleEntity() != null ? targetUser.getRoleEntity().getLevel() : Integer.MAX_VALUE;
        if (isSelf || targetLevel <= callerLevel) {
            throw new Forbidden("You don't have permission to update this user");
        }

        // 3) Reject a request that wouldn't actually change anything — every
        // field is either absent/blank (not sent) or already equal to what's
        // stored. Password can't be string-compared (it's hashed), so its
        // "unchanged" check re-verifies via passwordEncoder.matches instead;
        // a null stored password (Google-provisioned account, no local
        // password yet) means any non-blank password submitted is a real change.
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

        // 4) Apply only what was actually sent — blank/null fields keep
        // their current value instead of being wiped out.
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
        // Bug thật vừa vấp — cùng nguyên nhân với create_user(): FE gửi
        // hotelId lên (dropdown "Khách sạn phụ trách") nhưng
        // ReqUpdateAllLocalDTO trước đây không có field này nên bị Jackson
        // bỏ qua âm thầm, sửa user không bao giờ đổi được hotel phụ trách.
        // 0 (hotel "Hệ thống") vẫn bị chặn — chỉ StartupRunner được gán nó.
        if (req.getHotelId() != null) {
            if (req.getHotelId() == 0L) {
                throw new ExceptMessage("Cannot assign the system hotel (id 0) to a user");
            }
            Hotel hotel = this.hotelRepository.findById(req.getHotelId())
                    .orElseThrow(() -> new ExceptMessage("Hotel not found"));
            targetUser.setHotel(hotel);
        }
        // Gộp từ endpoint POST /users/{userId}/roles cũ (đã xoá, xem
        // ReqUpdateAllLocalDTO.roleId) — cùng 1 request sửa cả role. Chặn
        // gán role có level <= level của người gọi (không tự tạo ra người
        // ngang/mạnh hơn mình) — cùng quy ước RoleService.update_role/create;
        // endpoint addRole cũ hoàn toàn KHÔNG có check này, 1 owner/staff bất
        // kỳ có USER_UPDATE_ALL có thể tự gán ROLE_ADMIN cho bất kỳ ai, kể cả
        // chính mình (isSelf ở bước 2 chặn tự sửa hồ sơ mình rồi, nhưng gán
        // role mạnh hơn mình cho NGƯỜI KHÁC thì vẫn lọt).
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
            // Role/tokenVersion changed -> drop cached auth:user (after commit) so the next request
            // gets the new permissions and rejects the old tokens.
            this.authCacheService.evictUser(saved.getId());
        }
        ResUser resUser = new ResUser();
        resUser.setId(saved.getId());
        resUser.setEmail(saved.getEmail());
        resUser.setFullName(saved.getFullName());
        resUser.setPhone(saved.getPhone());
        resUser.setUsername(saved.getUserName());
        resUser.setCreatedAt(saved.getCreatedAt());
        resUser.setUpdatedAt(saved.getUpdatedAt());
        resUser.setCreatedBy(saved.getCreatedBy());
        resUser.setUpdatedBy(saved.getUpdatedBy());
        resUser.setHotelId(saved.getHotel() != null ? saved.getHotel().getId() : null);
        resUser.setRoleId(saved.getRoleEntity() != null ? saved.getRoleEntity().getId() : null);
        resUser.setRoleName(saved.getRoleEntity() != null ? saved.getRoleEntity().getRoleName() : null);
        return resUser;
    }

    // Admin forces one or more users to change their password — UserController.requirePasswordChange.
    // All-or-nothing: every id must exist and rank strictly below the caller, otherwise nothing is updated.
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

        // Caller level comes from the JWT user, never the request. Same level rules as update_All:
        // smaller level = higher rank, a user without a role is the lowest rank.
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

        // Event #3: flag + token_version bump in the same UPDATE (same transaction) -> old tokens revoked.
        targets.forEach(target -> {
            target.setRequirePasswordChange(true);
            target.incrementTokenVersion();
        });
        this.userRepository.saveAll(targets);
        this.authCacheService.evictUsers(userIds);
    }
}

