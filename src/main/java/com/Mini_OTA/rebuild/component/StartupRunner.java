package com.Mini_OTA.rebuild.component;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.service.LocationService;
import com.Mini_OTA.rebuild.service.MediaService;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.service.TourService;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.Normalizer;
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
    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final AmenityRepository amenityRepository;
    private final ViewRepository viewRepository;
    private final PlatformTransactionManager transactionManager;
    private final MediaService mediaService;
    private final RoomService roomService;
    private final TourService tourService;
    private final DiscountRoomTypeMigration discountRoomTypeMigration;
    private final DiscountSchemaCleanup discountSchemaCleanup;
    private final RoomCalendarBackfill roomCalendarBackfill;
    private final RoomTypePriceMigration roomTypePriceMigration;
    private final BookingBackfill bookingBackfill;
    private final LocationService locationService;
    private final AuthCacheService authCacheService;

    private static final Logger log = LoggerFactory.getLogger(StartupRunner.class);

    private static final List<String> HOTEL_AMENITIES = List.of(
            "Hồ bơi", "Bãi đỗ xe miễn phí", "Lễ tân 24/7", "Nhà hàng", "Phòng gym",
            "Đưa đón sân bay", "Spa", "Wifi khu vực chung");

    @Value("${app.seed.reset:false}")
    private boolean seedReset;

    @Value("${app.seed.admin-email:}")
    private String seedAdminEmail;
    @Value("${app.seed.admin-password:}")
    private String seedAdminPassword;
    @Value("${app.seed.owner-email:}")
    private String seedOwnerEmail;
    @Value("${app.seed.owner-password:}")
    private String seedOwnerPassword;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        discountRoomTypeMigration.run();
        seedPermissions();
        seedRoles();
        removeHotelCreateFromOwner();
        seedDefaultRole();
        ensureSingleDefaultRoleGuard();
        discountSchemaCleanup.run();
        roomCalendarBackfill.run();
        roomTypePriceMigration.run();
        bookingBackfill.run();
        seedSystemHotel();
        String emailAdmin = seedAdminEmail == null ? "" : seedAdminEmail.trim();
        String emailOwner = seedOwnerEmail == null ? "" : seedOwnerEmail.trim();
        if (emailAdmin.isEmpty() || seedAdminPassword == null || seedAdminPassword.isBlank()) {
            log.warn("SEED_ADMIN_EMAIL/SEED_ADMIN_PASSWORD chưa có trong .env — bỏ qua seed tài khoản admin");
        } else if (!this.userRepository.existsByEmail(emailAdmin)){
           Role adminRole = roleRepository
                   .findByRoleName("ROLE_ADMIN")
                   .orElseThrow(() -> new RuntimeException("ROLE_ADMIN not found"));
           User user=new User();
           user.setEmail(emailAdmin);
           user.setPassword(passwordEncoder.encode(seedAdminPassword));
           user.setRoleEntity(adminRole);
           hotelRepository.findById(0L).ifPresent(user::setHotel);
           this.userRepository.save(user);
       }
        this.userRepository.findByEmail(emailAdmin).ifPresent(admin -> {
            if (admin.getHotel() == null) {
                hotelRepository.findById(0L).ifPresent(admin::setHotel);
                this.userRepository.save(admin);
            }
        });
        if (emailOwner.isEmpty() || seedOwnerPassword == null || seedOwnerPassword.isBlank()) {
            log.warn("SEED_OWNER_EMAIL/SEED_OWNER_PASSWORD chưa có trong .env — bỏ qua seed tài khoản owner");
        } else if (!this.userRepository.existsByEmail(emailOwner)){
            Role ownerRole = roleRepository
                    .findByRoleName("ROLE_OWNER")
                    .orElseThrow(() -> new RuntimeException("ROLE_OWNER not found"));
            User user=new User();
            user.setEmail(emailOwner);
            user.setPassword(passwordEncoder.encode(seedOwnerPassword));
            user.setRoleEntity(ownerRole);
            this.userRepository.save(user);
        }

        seedReferenceData();

        mediaService.syncLegacyThumbnailsFromMediaAssets();

      roomService.recalculateAllHotelAveragePrices();

        tourService.ensureAllScenes();
    }

    public void seedSystemHotel() {
        if (hotelRepository.existsById(0L)) return;
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            hotelRepository.enableZeroAutoIncrementForThisSession();
            hotelRepository.insertSystemHotelRow("Hệ thống", "N/A");
        });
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
        } else {
            roleRepository.findAllRoles().stream()
                    .filter(r -> "ROLE_ADMIN".equals(r.getRoleName()))
                    .findFirst()
                    .ifPresent(adminRole -> {
                        Set<Permission> current = adminRole.getPermissions();
                        if (current == null || !current.containsAll(permissionSet)) {
                            Set<Permission> merged = current == null ? new HashSet<>() : new HashSet<>(current);
                            merged.addAll(permissionSet);
                            adminRole.setPermissions(merged);
                            roleRepository.save(adminRole);
                        }
                    });
        }

        Map<String, Permission> permissionByName = permissionSet.stream()
                .collect(Collectors.toMap(Permission::getPermissionName, p -> p));

        if (!roleRepository.existsByRoleName("ROLE_OWNER")) {
            Role role = new Role();
            role.setRoleName("ROLE_OWNER");
            role.setLevel(2);
            role.setActive(true);
            role.setDescription("Hotel owner role");
            role.setPermissions(ownerPermissions(permissionByName));
            roleRepository.save(role);
        }
        if (!roleRepository.existsByRoleName("ROLE_STAFF")) {
            Role role = new Role();
            role.setRoleName("ROLE_STAFF");
            role.setLevel(3);
            role.setActive(true);
            role.setDescription("Hotel staff role");
            role.setPermissions(staffPermissions(permissionByName));
            roleRepository.save(role);
        }
        if (!roleRepository.existsByRoleName("CUSTOMER")) {
            Role role = new Role();
            role.setRoleName("CUSTOMER");
            role.setLevel(4);
            role.setActive(true);
            role.setDescription("Customer role");
            role.setPermissions(customerPermissions(permissionByName));
            roleRepository.save(role);
        }
    }

    private void removeHotelCreateFromOwner() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                roleRepository.findAllRoles().stream()
                        .filter(r -> "ROLE_OWNER".equals(r.getRoleName()))
                        .findFirst()
                        .ifPresent(owner -> {
                            Set<Permission> perms = owner.getPermissions();
                            if (perms != null && perms.removeIf(p -> "HOTEL_CREATE".equals(p.getPermissionName()))) {
                                roleRepository.save(owner);
                                authCacheService.evictRole(owner.getId());
                                log.info("Removed HOTEL_CREATE from ROLE_OWNER");
                            }
                        }));
    }

    private void seedDefaultRole() {
        List<Role> defaults = roleRepository.findAllByIsDefaultTrue();
        if (defaults.isEmpty()) {
            Role customer = roleRepository.findByRoleName("CUSTOMER")
                    .orElseThrow(() -> new RuntimeException("CUSTOMER not found"));
            customer.setIsDefault(true);
            roleRepository.save(customer);
            return;
        }
        if (defaults.size() > 1) {
            Role keep = defaults.stream().max(Comparator.comparing(Role::getLevel)).get();
            for (Role r : defaults) {
                if (!r.getId().equals(keep.getId())) {
                    r.setIsDefault(false);
                    roleRepository.save(r);
                }
            }
            log.warn("Found {} default roles, kept {} as the only default", defaults.size(), keep.getRoleName());
        }
    }

    private void ensureSingleDefaultRoleGuard() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            if (roleRepository.countDefaultGuardColumn() == 0) {
                roleRepository.addDefaultGuardColumn();
            }
            if (roleRepository.countDefaultGuardIndex() == 0) {
                roleRepository.addDefaultGuardIndex();
            }
        });
    }

    private Set<Permission> permissionsByNames(Map<String, Permission> byName, String... names) {
        Set<Permission> result = new HashSet<>();
        for (String name : names) {
            Permission p = byName.get(name);
            if (p != null) {
                result.add(p);
            }
        }
        return result;
    }

    private Set<Permission> ownerPermissions(Map<String, Permission> byName) {
        return permissionsByNames(byName,
                "HOTEL_READ", "HOTEL_UPDATE_OWN", "HOTEL_DELETE_OWN",
                "ROOM_CREATE", "ROOM_READ", "ROOM_UPDATE_OWN", "ROOM_DELETE_OWN",
                "ROOM_IMAGE_CREATE", "ROOM_IMAGE_DELETE",
                "ROOM_TYPE_CREATE", "ROOM_TYPE_READ", "ROOM_TYPE_UPDATE", "ROOM_TYPE_DELETE",
                "AMENITY_READ",
                "VIEW_READ",
                "DISCOUNT_CREATE", "DISCOUNT_READ", "DISCOUNT_UPDATE", "DISCOUNT_DELETE",
                "BOOKING_READ_HOTEL", "BOOKING_CANCEL_ROOM",
                "USER_READ_ALL", "USER_READ_OWN", "USER_UPDATE_OWN");
    }

    private Set<Permission> staffPermissions(Map<String, Permission> byName) {
        return permissionsByNames(byName,
                "BOOKING_CREATE", "BOOKING_READ_HOTEL", "BOOKING_CANCEL_ROOM",
                "ROOM_READ", "HOTEL_READ",
                "USER_READ_OWN", "USER_UPDATE_OWN");
    }

    private Set<Permission> customerPermissions(Map<String, Permission> byName) {
        return permissionsByNames(byName,
                "BOOKING_CREATE", "BOOKING_READ_OWN", "BOOKING_CANCEL_OWN",
                "REVIEW_CREATE", "REVIEW_READ", "REVIEW_UPDATE", "REVIEW_DELETE",
                "WISHLIST_CREATE", "WISHLIST_READ", "WISHLIST_DELETE",
                "USER_READ_OWN", "USER_UPDATE_OWN",
                "HOTEL_READ", "ROOM_READ");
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

    private void seedReferenceData() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        SeedData data;
        try (InputStream is = new ClassPathResource("seed/hotels-rooms.json").getInputStream()) {
            data = mapper.readValue(is, SeedData.class);
        }

        List<String> seedProvinceCodes = data.provinces.stream().map(p -> p.code).toList();
        long existingSeedProvinces = provinceRepository.countByIdIn(seedProvinceCodes);
        if (!seedReset) {
            if (existingSeedProvinces == seedProvinceCodes.size()) {
                return;
            }
            if (existingSeedProvinces > 0) {
                log.warn("Seed data partially present ({}/{} provinces) — skipping seed. "
                                + "Set app.seed.reset=true (APP_SEED_RESET=true) once to wipe and re-seed.",
                        existingSeedProvinces, seedProvinceCodes.size());
                return;
            }
        }

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            if (seedReset) {
                log.warn("app.seed.reset=true: wiping ALL hotels/rooms/room types/amenities/views/wards/provinces and re-seeding");
                wipeSeedData();
            }
            insertSeedData(data);
        });
        locationService.evictAll();
        log.info("Seeded {} provinces, {} room types, {} amenities, {} views from seed/hotels-rooms.json",
                data.provinces.size(), data.roomTypes.size(), data.amenities.size(), data.views.size());
    }

    private void insertSeedData(SeedData data) {

        Map<String, Ward> wardsByProvinceAndName = new HashMap<>();
        for (SeedProvince p : data.provinces) {
            Province province = new Province();
            province.setId(p.code);
            province.setName(p.name);
            province = provinceRepository.save(province);

            List<Ward> wards = new ArrayList<>();
            for (SeedWard w : p.wards) {
                Ward ward = new Ward();
                ward.setId(w.code);
                ward.setName(w.name);
                ward.setProvince(province);
                wards.add(ward);
            }
            for (Ward saved : wardRepository.saveAll(wards)) {
                wardsByProvinceAndName.put(p.name + "||" + saved.getName(), saved);
            }
        }

        Map<String, Amenities> amenitiesByName = new HashMap<>();
        for (String name : data.amenities) {
            if (amenityRepository.existsByNameIgnoreCaseAndScope(name, AmenityScope.ROOM)) {
                continue;
            }
            Amenities entity = new Amenities();
            entity.setName(name);
            entity.setIcon(slugify(name));
            entity.setScope(AmenityScope.ROOM);
            entity = amenityRepository.save(entity);
            amenitiesByName.put(name, entity);
        }
        for (String name : HOTEL_AMENITIES) {
            if (amenityRepository.existsByNameIgnoreCaseAndScope(name, AmenityScope.HOTEL)) {
                continue;
            }
            Amenities entity = new Amenities();
            entity.setName(name);
            entity.setIcon(slugify(name));
            entity.setScope(AmenityScope.HOTEL);
            amenityRepository.save(entity);
        }

        Map<String, View> viewsByName = new HashMap<>();
        for (String name : data.views) {
            if (Boolean.TRUE.equals(viewRepository.existsByName(name))) {
                continue;
            }
            View entity = new View();
            entity.setName(name);
            entity.setIcon(slugify(name));
            entity = viewRepository.save(entity);
            viewsByName.put(name, entity);
        }
    }

    private void wipeSeedData() {
        roomRepository.deleteAll();
        hotelRepository.deleteAll();

        List<User> seedOwners = userRepository.findAll().stream()
                .filter(u -> u.getEmail() != null && u.getEmail().startsWith("seed.owner"))
                .toList();
        userRepository.deleteAll(seedOwners);

        amenityRepository.deleteAll();
        viewRepository.deleteAll();
        wardRepository.deleteAll();
        provinceRepository.deleteAll();
    }

    private String slugify(String vietnameseName) {
        String noDiacritics = Normalizer.normalize(vietnameseName, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        return noDiacritics.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class SeedData {
        public List<SeedProvince> provinces;
        public List<SeedRoomType> roomTypes;
        public List<String> amenities;
        public List<String> views;
    }

    private static class SeedProvince {
        public String code;
        public String name;
        public List<SeedWard> wards;
    }

    private static class SeedWard {
        public String code;
        public String name;
    }

    private static class SeedRoomType {
        public String key;
        public String label;
    }
}
