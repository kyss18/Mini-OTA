package com.Mini_OTA.rebuild.component;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class StartupRunner implements ApplicationRunner {
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final PermissionsRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final ProvinceRepository provinceRepository;
    private final WardRepository wardRepository;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        seedPermissions();
        seedRoles();
        seedLocations();
        String emailAdmin="admin@gmail.com";
        String emailOwner="utkim113@gmail.com";
       if (!this.userRepository.existsByEmail(emailAdmin)){
           Role adminRole = roleRepository
                   .findByRoleName("ROLE_ADMIN")
                   .orElseThrow(() -> new RuntimeException("ROLE_ADMIN not found"));
           User user=new User();
           user.setEmail(emailAdmin);
           //123456
           user.setPassword(passwordEncoder.encode("123456"));
           user.setRoles(Set.of(adminRole));
           user.setRole(RoleEnum.ADMIN);
           this.userRepository.save(user);
       }
        if (!this.userRepository.existsByEmail(emailOwner)){
            Role ownerRole = roleRepository
                    .findByRoleName("ROLE_OWNER")
                    .orElseThrow(() -> new RuntimeException("ROLE_OWNER not found"));
            User user=new User();
            user.setEmail(emailOwner);
            //123456
            user.setPassword(passwordEncoder.encode("123456"));
            user.setRoles(Set.of(ownerRole));
            user.setRole(RoleEnum.ADMIN);
            this.userRepository.save(user);
        }

    }
    private void seedRoles() {
        boolean exists = roleRepository.existsByRoleName("ROLE_ADMIN");
        Set<Permission> permissionSet= new HashSet<>(this.permissionRepository.findAll());
        if (!exists) {
            Role role = new Role();
            role.setRoleName("ROLE_ADMIN");
            role.setLevel(1);
            role.setActive(true);
            role.setDescription("Admin role");
            role.setPermissions(permissionSet);
            roleRepository.save(role);
        }
        boolean exists2 = roleRepository.existsByRoleName("ROLE_OWNER");
        if (!exists2) {

            Set<String> ownerPermissionNames = Set.of(
                    "USER_UPDATE_OWN",
                    "BOOKING_CANCEL_ROOM",
                    "HOTEL_CREATE",
                    "USER_READ_OWN",
                    "HOTEL_READ",

                    "HOTEL_UPDATE_OWN",

                    "HOTEL_DELETE_OWN",

                    "ROOM_CREATE",

                    "ROOM_READ",

                    "ROOM_UPDATE_OWN",

                    "ROOM_DELETE_OWN",

                    "ROOM_IMAGE_CREATE",

                    "ROOM_IMAGE_DELETE",

                    "DISCOUNT_CREATE",

                    "DISCOUNT_READ",

                    "DISCOUNT_UPDATE",

                    "DISCOUNT_DELETE",

                    "BOOKING_VIEW_ALL",

                    "REVIEW_READ",

                    "AMENITY_READ",

                    "ROOM_TYPE_READ",

                    "VIEW_READ"

            );
            Set<Permission> ownerPermissions =

                    permissionRepository.findAll()

                            .stream()

                            .filter(permission ->

                                    ownerPermissionNames.contains(

                                            permission.getPermissionName()

                                    )

                            )

                            .collect(Collectors.toSet());
            Role role = new Role();
            role.setRoleName("ROLE_OWNER");
            role.setLevel(2);
            role.setActive(true);
            role.setDescription("Manager role");
            role.setPermissions(ownerPermissions);
            roleRepository.save(role);
        }

    }
    private void seedLocations() {

        if (provinceRepository.count() > 0) {
            return;
        }

        // ========================
        // Ho Chi Minh City
        // ========================
        Province hcm = new Province();
        hcm.setName("Ho Chi Minh City");
        hcm = provinceRepository.save(hcm);

        Ward thanhMyTay = new Ward();
        thanhMyTay.setName("Thanh My Tay");
        thanhMyTay.setProvince(hcm);

        Ward benThanh = new Ward();
        benThanh.setName("Ben Thanh");
        benThanh.setProvince(hcm);

        Ward tanDinh = new Ward();
        tanDinh.setName("Tan Dinh");
        tanDinh.setProvince(hcm);

        wardRepository.saveAll(
                List.of(
                        thanhMyTay,
                        benThanh,
                        tanDinh
                )
        );


        // ========================
        // Ha Noi
        // ========================
        Province haNoi = new Province();
        haNoi.setName("Ha Noi");
        haNoi = provinceRepository.save(haNoi);

        Ward hoanKiem = new Ward();
        hoanKiem.setName("Hoan Kiem");
        hoanKiem.setProvince(haNoi);

        Ward baDinh = new Ward();
        baDinh.setName("Ba Dinh");
        baDinh.setProvince(haNoi);

        Ward tayHo = new Ward();
        tayHo.setName("Tay Ho");
        tayHo.setProvince(haNoi);

        wardRepository.saveAll(
                List.of(
                        hoanKiem,
                        baDinh,
                        tayHo
                )
        );


        // ========================
        // Da Nang
        // ========================
        Province daNang = new Province();
        daNang.setName("Da Nang");
        daNang = provinceRepository.save(daNang);

        Ward haiChau = new Ward();
        haiChau.setName("Hai Chau");
        haiChau.setProvince(daNang);

        Ward anHai = new Ward();
        anHai.setName("An Hai");
        anHai.setProvince(daNang);

        wardRepository.saveAll(
                List.of(
                        haiChau,
                        anHai
                )
        );
    }
    private void seedPermissions() {

        Map<String, String> permissions = Map.ofEntries(


                Map.entry("BOOKING_CANCEL_ALL", "BOOKING"),
                Map.entry("AMENITY_CREATE", "AMENITY"),

                Map.entry("AMENITY_READ", "AMENITY"),

                Map.entry("AMENITY_UPDATE", "AMENITY"),

                Map.entry("AMENITY_DELETE", "AMENITY"),

                Map.entry("BOOKING_CREATE", "BOOKING"),
                Map.entry("BOOKING_READ_ALL", "BOOKING"),
                Map.entry("BOOKING_READ_OWN", "BOOKING"),
                Map.entry("BOOKING_READ_HOTEL", "BOOKING"),
                Map.entry("BOOKING_CANCEL_OWN", "BOOKING"),
                Map.entry("BOOKING_CANCEL_ROOM", "BOOKING"),

                Map.entry("DISCOUNT_CREATE", "DISCOUNT"),

                Map.entry("DISCOUNT_READ", "DISCOUNT"),

                Map.entry("DISCOUNT_UPDATE", "DISCOUNT"),

                Map.entry("DISCOUNT_DELETE", "DISCOUNT"),

                Map.entry("HOTEL_CREATE", "HOTEL"),

                Map.entry("HOTEL_READ", "HOTEL"),

                Map.entry("HOTEL_UPDATE_OWN", "HOTEL"),

                Map.entry("HOTEL_UPDATE_ALL", "HOTEL"),

                Map.entry("HOTEL_DELETE_OWN", "HOTEL"),

                Map.entry("HOTEL_DELETE_ALL", "HOTEL"),

                Map.entry("REVIEW_CREATE", "REVIEW"),

                Map.entry("REVIEW_READ", "REVIEW"),

                Map.entry("REVIEW_UPDATE", "REVIEW"),

                Map.entry("REVIEW_DELETE", "REVIEW"),

                Map.entry("ROOM_CREATE", "ROOM"),

                Map.entry("ROOM_READ", "ROOM"),

                Map.entry("ROOM_UPDATE_OWN", "ROOM"),

                Map.entry("ROOM_UPDATE_ALL", "ROOM"),

                Map.entry("ROOM_DELETE_OWN", "ROOM"),

                Map.entry("ROOM_DELETE_ALL", "ROOM"),

                Map.entry("ROOM_IMAGE_CREATE", "ROOM_IMAGE"),

                Map.entry("ROOM_IMAGE_DELETE", "ROOM_IMAGE"),

                Map.entry("ROOM_TYPE_CREATE", "ROOM_TYPE"),

                Map.entry("ROOM_TYPE_READ", "ROOM_TYPE"),

                Map.entry("ROOM_TYPE_UPDATE", "ROOM_TYPE"),

                Map.entry("ROOM_TYPE_DELETE", "ROOM_TYPE"),
                Map.entry("USER_CREATE", "USER"),
                Map.entry("USER_READ_ALL", "USER"),
                Map.entry("USER_READ_OWN", "USER"),

                Map.entry("USER_UPDATE_OWN", "USER"),
                Map.entry("USER_UPDATE_ALL", "USER"),

                Map.entry("USER_DELETE", "USER"),

                Map.entry("VIEW_CREATE", "VIEW"),

                Map.entry("VIEW_READ", "VIEW"),

                Map.entry("VIEW_UPDATE", "VIEW"),

                Map.entry("VIEW_DELETE", "VIEW"),

                Map.entry("WISHLIST_CREATE", "WISHLIST"),

                Map.entry("WISHLIST_READ", "WISHLIST"),

                Map.entry("WISHLIST_DELETE", "WISHLIST"),

                Map.entry("ROLE_CREATE", "ROLE"),

                Map.entry("ROLE_READ", "ROLE"),

                Map.entry("ROLE_UPDATE", "ROLE"),

                Map.entry("ROLE_DELETE", "ROLE"),

                Map.entry("ROLE_ASSIGN_PERMISSION", "ROLE"),

                Map.entry("PERMISSION_READ", "PERMISSION")

        );

        Set<String> existing = permissionRepository.findAll()

                .stream()

                .map(Permission::getPermissionName)

                .collect(Collectors.toSet());

        List<Permission> missing = permissions.entrySet()

                .stream()

                .filter(entry -> !existing.contains(entry.getKey()))

                .map(entry -> {

                    Permission permission = new Permission();

                    permission.setPermissionName(entry.getKey());

                    permission.setModule(entry.getValue());

                    return permission;

                })

                .toList();

        permissionRepository.saveAll(missing);

    }
}
