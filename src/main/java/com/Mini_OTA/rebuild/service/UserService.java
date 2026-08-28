package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.config.SecurityConfig;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Users.*;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.domain.response.Users.ResUserPagniate;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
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

    public UserService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional
    public ResUser create_user(ReqCreateUserDTO req) throws ExceptMessage {
        Optional<User> optionalUser = this.userRepository.findByEmail(req.getEmail());
        if (optionalUser.isPresent()) {
            throw new ExceptMessage("Email already exists");
        }
        User user = new User();
        user.setEmail(req.getEmail());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRole(req.getRole());
        user.setFullName(req.getFullName());
        user.setPhone(req.getPhone());
        user.setUserName(req.getUsername());
        User save_user = this.userRepository.save(user);
        ResUser resUserCreate = new ResUser();
        resUserCreate.setEmail(save_user.getEmail());
        resUserCreate.setFullName(save_user.getFullName());
        resUserCreate.setPhone(save_user.getPhone());
        resUserCreate.setUsername(save_user.getUserName());
        resUserCreate.setRole(save_user.getRole());
        resUserCreate.setCreatedAt(save_user.getCreatedAt());
        resUserCreate.setUpdatedAt(save_user.getUpdatedAt());
        resUserCreate.setCreatedBy(save_user.getCreatedBy());
        resUserCreate.setUpdatedBy(save_user.getUpdatedBy());
        return resUserCreate;
    }

    public User findByRefreshTokenAndEmail(String ref, String email) {
        Optional<User> user_Optional = this.userRepository.findByRefreshTokenAndEmail(ref, email);

        return (user_Optional.isPresent()) ? user_Optional.get() : null;
    }

    // Get user by email
    public User save_user(User user) {
        return this.userRepository.save(user);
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


    public Optional<User> findByEmail(String email) {

        return this.userRepository.findByEmail(email);
    }

    @Cacheable(value = "users", key = "#id")
    public ResUser fetch_id(Long id) throws ExceptMessage {
        Optional<User> optionalUser = this.userRepository.findById(id);
        if (optionalUser.isPresent()) {

            ResUser resUserCreate = new ResUser();
            resUserCreate.setId(optionalUser.get().getId());
            resUserCreate.setEmail(optionalUser.get().getEmail());
            resUserCreate.setFullName(optionalUser.get().getFullName());
            resUserCreate.setPhone(optionalUser.get().getPhone());
            resUserCreate.setUsername(optionalUser.get().getUserName());
            resUserCreate.setRole(optionalUser.get().getRole());
            resUserCreate.setCreatedAt(optionalUser.get().getCreatedAt());
            resUserCreate.setUpdatedAt(optionalUser.get().getUpdatedAt());
            resUserCreate.setCreatedBy(optionalUser.get().getCreatedBy());
            resUserCreate.setUpdatedBy(optionalUser.get().getUpdatedBy());
            return resUserCreate;
        }
        throw new ExceptMessage("Id isn't exist");
    }

    public void delete(Long id) throws ExceptMessage {
        Optional<User> optionalUser = this.userRepository.findById(id);
        if (optionalUser.isPresent()) {
            this.userRepository.deleteById(id);
        } else {
            throw new ExceptMessage("Id isn't exist");
        }
    }

    public ResUser update(ReqUpdateUserDTO req) throws ExceptMessage {
        Optional<User> optionalUser = this.userRepository.findById(req.getId());
        if (optionalUser.isPresent()) {
            User user = optionalUser.get();
            user.setEmail(req.getEmail());
            user.setPassword(req.getPassword());
            user.setRole(req.getRole());
            user.setFullName(req.getFullName());
            user.setPhone(req.getPhone());
            user.setUserName(req.getUsername());
            User save_user = this.userRepository.save(user);
            ResUser resUserUpdate = new ResUser();
            resUserUpdate.setRole(save_user.getRole());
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
    public ResUserPagniate fetch_all(Specification<User> specification, Pageable pageable) {
        int current = (pageable.getPageNumber()) + 1;
        int pageSize = pageable.getPageSize();
        Page<User> page = this.userRepository.findAll(specification, pageable);
        ResUserPagniate resUserPagniate = new ResUserPagniate();
        Meta metaGet = new Meta();
        metaGet.setCurrent(current);
        metaGet.setPageSize(pageSize);
        metaGet.setTotal(page.getTotalElements());
        metaGet.setTotalPages(page.getTotalPages());
        List<ResUser> resUserList = new ArrayList<>();
        page.getContent().stream().forEach(t -> {
            ResUser resUser = new ResUser();
            resUser.setEmail(t.getEmail());
            resUser.setId(t.getId());
            resUser.setFullName(t.getFullName());
            resUser.setPhone(t.getPhone());
            resUser.setUsername(t.getUserName());
            resUser.setRole(t.getRole());
            resUser.setCreatedAt(t.getCreatedAt());
            resUser.setUpdatedAt(t.getUpdatedAt());
            resUser.setCreatedBy(t.getCreatedBy());
            resUser.setUpdatedBy(t.getUpdatedBy());
            resUserList.add(resUser);
        });
        resUserPagniate.setMeta(metaGet);
        resUserPagniate.setResult(resUserList);

        return resUserPagniate;
    }

    public User addroles(Long id, UserRoleRequest userRoleRequest) throws NotFound {
        User user = this.userRepository.findById(id).orElseThrow(() -> new NotFound("User not found"));
        Set<Role> reqrole = new HashSet<>(this.roleRepository.findAllById(userRoleRequest.getRoleIds()));
        Set<Long> reqroleId = reqrole.stream().map(Role::getId).collect(Collectors.toSet());
        if (!reqroleId.containsAll(userRoleRequest.getRoleIds())) {
            throw new NotFound("Role not found");
        }
        user.setRoles(reqrole);
        return this.userRepository.save(user);
    }

    //User update own
    public User update_own(ReqUpdateMeLocal reqUpdateMeLocal) throws NotFound, ExceptMessage {
        Long id = JwtUtils.getIdUserLogin();
        String password = reqUpdateMeLocal.getPassword();
        Optional<User> optionalUser = this.userRepository.findById(id);
        if (optionalUser.isPresent()) {
            User user = optionalUser.get();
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
            user.setEmail(reqUpdateMeLocal.getEmail());
            user.setFullName(reqUpdateMeLocal.getFullName());
            user.setPhone(reqUpdateMeLocal.getPhone());
            user.setUserName(reqUpdateMeLocal.getUsername());
            return this.userRepository.save(user);
        }
        throw new NotFound("User not found");
    }

    public User update_All(ReqUpdateAllLocalDTO reqUpdateAllLocalDTO) throws NotFound, Forbidden {
        Long id_user = JwtUtils.getIdUserLogin();
        //cannot update its self
        if (id_user.equals(reqUpdateAllLocalDTO.getId())) {
            throw new Forbidden("You cannot update your own information");
        }

        Optional<User> optionalUser = this.userRepository.updateUserALL(id_user);
        Optional<User> optionalUserupdate = this.userRepository.updateUserALL(reqUpdateAllLocalDTO.getId());
        if (optionalUserupdate.isEmpty()) {
            throw new NotFound("User not found");
        }
        User userUpdate = optionalUserupdate.get();
        User user = optionalUser.get();
        Set<Role> user_role_update = userUpdate.getRoles();
        Set<Role> user_role = user.getRoles();
        Integer level_user_update = user_role_update.stream().mapToInt(Role::getLevel).min().orElse(0);
        Integer level_user = user_role.stream().mapToInt(Role::getLevel).min().orElse(0);
        //cannot with higher Role
        if (level_user >= level_user_update) {
            throw new Forbidden("You cannot update user with higher role");
        }
        userUpdate.setEmail(reqUpdateAllLocalDTO.getEmail());
        userUpdate.setFullName(reqUpdateAllLocalDTO.getFullName());
        userUpdate.setPhone(reqUpdateAllLocalDTO.getPhone());
        userUpdate.setUserName(reqUpdateAllLocalDTO.getUsername());
        return this.userRepository.save(userUpdate);
    }

    }

