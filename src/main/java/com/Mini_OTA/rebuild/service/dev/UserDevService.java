package com.Mini_OTA.rebuild.service.dev;

import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqCreateOwnerDTO;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Dev-only user helpers (see UserDevController).
@Service
@Profile("dev")
public class UserDevService {
    private static final String OWNER_ROLE = "ROLE_OWNER";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserDevService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Create a ROLE_OWNER account with NO hotel. The owner logs in and calls
    // POST /api/v1/hotels later; HotelService.create links the hotel because
    // user.hotel is still null.
    @Transactional(rollbackFor = Exception.class)
    public ResUser createOwner(ReqCreateOwnerDTO req) throws ExceptMessage {
        if (this.userRepository.findByEmail(req.getEmail()).isPresent()) {
            throw new Confict("Email already exists");
        }
        Role ownerRole = this.roleRepository.findByRoleName(OWNER_ROLE)
                .orElseThrow(() -> new ExceptMessage(OWNER_ROLE + " not found"));

        User user = new User();
        user.setEmail(req.getEmail());
        user.setPassword(this.passwordEncoder.encode(req.getPassword()));
        user.setFullName(req.getFullName());
        user.setUserName(req.getUsername());
        user.setPhone(req.getPhone());
        user.setRoleEntity(ownerRole);
        User saved = this.userRepository.save(user);

        ResUser res = new ResUser();
        res.setId(saved.getId());
        res.setEmail(saved.getEmail());
        res.setFullName(saved.getFullName());
        res.setUsername(saved.getUserName());
        res.setPhone(saved.getPhone());
        res.setRoleId(ownerRole.getId());
        res.setRoleName(ownerRole.getRoleName());
        res.setHotelId(null);
        res.setCreatedAt(saved.getCreatedAt());
        res.setUpdatedAt(saved.getUpdatedAt());
        res.setCreatedBy(saved.getCreatedBy());
        res.setUpdatedBy(saved.getUpdatedBy());
        return res;
    }
}
