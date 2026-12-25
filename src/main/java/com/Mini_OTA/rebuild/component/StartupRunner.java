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

    // true = XOÁ SẠCH hotel/room/room type/amenity/view/ward/province rồi seed
    // lại từ hotels-rooms.json. Chỉ bật 1 lần khi thật sự muốn reset dữ liệu
    // (APP_SEED_RESET=true trong .env), chạy xong nhớ tắt lại — mặc định false:
    // KHÔNG bao giờ tự xoá dữ liệu người dùng / dữ liệu thêm tay.
    @Value("${app.seed.reset:false}")
    private boolean seedReset;

    // Tài khoản seed (admin + owner) — lấy từ .env, KHÔNG hardcode trong code.
    // Thiếu email/mật khẩu thì bỏ qua bước tạo tài khoản đó (chỉ log cảnh báo).
    // Mật khẩu chỉ dùng khi tạo mới; đổi trong .env không đổi mật khẩu tài khoản đã có.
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
        seedPermissions();
        seedRoles();
        removeHotelCreateFromOwner();
        seedDefaultRole();
        ensureSingleDefaultRoleGuard();
        // Bỏ bảng/cột Discount cũ mà ddl-auto=update không tự xoá (xem DiscountSchemaCleanup).
        discountSchemaCleanup.run();
        // Fill room_calendar from bookings created before the table existed (see RoomCalendarBackfill).
        roomCalendarBackfill.run();
        // Giá nằm ở room_types: bỏ rooms.price + room_images (xem RoomTypePriceMigration).
        roomTypePriceMigration.run();
        // hotel_id + created_at/created_by cho booking cũ (xem BookingBackfill).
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
           // hotelId = 0 = admin toàn hệ thống, quản lý tất cả hotel — phân
           // biệt với customer (hotelId = null, không gán field này khi tạo
           // tài khoản, xem UserService.create_user). owner/staff thật (hotel
           // != null, != 0) được gán ở nơi tạo tài khoản
           // nhân viên tương ứng.
           hotelRepository.findById(0L).ifPresent(user::setHotel);
           this.userRepository.save(user);
       }
        // Backfill cho admin đã tồn tại TỪ TRƯỚC lần seed này (vd. DB seed từ
        // lâu, trước khi có khái niệm hotelId=0) — nhánh tạo mới ở trên chỉ
        // chạy đúng 1 lần lúc DB rỗng nên không tự sửa được tài khoản admin
        // đã có sẵn.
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

        // Mỗi ảnh PANORAMA đều phải có scene tương ứng trong tour (ảnh upload từ
        // trước khi có cơ chế tự sinh) — xem TourService.ensureAllScenes.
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

        // ROLE_OWNER was already referenced below (emailOwner block), but nothing ever created it — a truly fresh DB
        // crashed at startup with "ROLE_OWNER not found". Seeding OWNER/STAFF/
        // CUSTOMER here below ADMIN gives a real 4-level hierarchy (1/2/3/4) to
        // exercise GET /admin/users against.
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
        // Named "CUSTOMER" (no ROLE_ prefix) to match
        // roleRepository.findByRoleName("CUSTOMER") already used in
        // UserService.create_user to bonus-assign self-registered users —
        // that lookup silently no-op'd until now since "CUSTOMER" never existed.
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

    // DBs seeded before this change gave ROLE_OWNER HOTEL_CREATE. Hotels are
    // now created by admin only (POST /hotels with userIds), so strip it on
    // every startup. Note: re-granting it to ROLE_OWNER via the Role API is
    // undone at the next restart. Evicts auth:role:{id} (Redis survives restarts).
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

    // Exactly one default role after startup. Fresh DB (or a DB from before
    // Role.isDefault existed) -> CUSTOMER becomes the default. If somehow more
    // than one default exists (DB without the unique guard yet), keep the
    // least-privileged one (largest level) and clear the rest, so the unique
    // index below can be created. Never touches a DB that already has one.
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

    // DB-level "at most one default role": generated column default_guard =
    // 1 when is_default, else NULL, with a UNIQUE index (MySQL allows many
    // NULLs). ddl-auto=update cannot express this, so it is added here once,
    // the same way seedSystemHotel() runs its MySQL-specific statements.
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
                // No HOTEL_CREATE: only admin creates hotels and picks their users.
                "HOTEL_READ", "HOTEL_UPDATE_OWN", "HOTEL_DELETE_OWN",
                "ROOM_CREATE", "ROOM_READ", "ROOM_UPDATE_OWN", "ROOM_DELETE_OWN",
                "ROOM_IMAGE_CREATE", "ROOM_IMAGE_DELETE",
                "ROOM_TYPE_CREATE", "ROOM_TYPE_READ", "ROOM_TYPE_UPDATE", "ROOM_TYPE_DELETE",
                // Chỉ ADMIN được CRUD tiện nghi/view (RemakeRelationship.md) —
                // owner chỉ đọc và gán (tiện nghi ROOM cho loại phòng, HOTEL cho hotel).
                "AMENITY_READ",
                "VIEW_READ",
                "DISCOUNT_CREATE", "DISCOUNT_READ", "DISCOUNT_UPDATE", "DISCOUNT_DELETE",
                "BOOKING_READ_HOTEL", "BOOKING_CANCEL_ROOM",
                // USER_READ_ALL included so a level-2 OWNER can exercise
                // GET /admin/users and see the hierarchy filter apply (matches
                // the spec's own worked example of a non-ADMIN caller with this permission).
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

    // ========================================================================
    // Seed dữ liệu tham chiếu: tỉnh/ward (mã hành chính VN thật), room type,
    // amenity, view — từ resources/seed/hotels-rooms.json. KHÔNG seed hotel/
    // room nữa: hotel tạo qua API (POST /hotels, hoặc POST /devhotel ở
    // profile dev). Các mảng hotels/testHotels trong JSON bị bỏ qua.
    //
    // Chỉ seed khi DB CHƯA có các tỉnh của file seed (DB mới). Đã có -> bỏ
    // qua, không bao giờ tự xoá: dữ liệu owner tạo qua API hay import thêm
    // (vd. docs/seed/california-bay-area.sql) được giữ nguyên qua mọi lần
    // khởi động. Muốn xoá sạch + seed lại (vd. sau khi đổi JSON) thì bật
    // app.seed.reset=true đúng 1 lần.
    //
    // Xoá + seed chạy trong 1 TransactionTemplate — lỗi giữa chừng rollback
    // sạch thay vì để lại dữ liệu dở dang.
    private void seedReferenceData() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        SeedData data;
        try (InputStream is = new ClassPathResource("seed/hotels-rooms.json").getInputStream()) {
            data = mapper.readValue(is, SeedData.class);
        }

        // Nhận diện "đã seed" bằng chính các tỉnh của file seed (mã hành chính
        // cố định), KHÔNG so tổng số phòng/ward cả DB như trước — trước đây
        // owner tạo thêm 1 phòng hay import thêm dữ liệu (vd. California) là
        // tổng lệch -> lần khởi động sau xoá sạch toàn bộ hotel/room/ward.
        List<String> seedProvinceCodes = data.provinces.stream().map(p -> p.code).toList();
        long existingSeedProvinces = provinceRepository.countByIdIn(seedProvinceCodes);
        if (!seedReset) {
            if (existingSeedProvinces == seedProvinceCodes.size()) {
                return; // đã seed rồi — giữ nguyên mọi dữ liệu hiện có
            }
            if (existingSeedProvinces > 0) {
                log.warn("Seed data partially present ({}/{} provinces) — skipping seed. "
                                + "Set app.seed.reset=true (APP_SEED_RESET=true) once to wipe and re-seed.",
                        existingSeedProvinces, seedProvinceCodes.size());
                return;
            }
        }

        // 1 transaction thật cho cả xoá + seed (trước đây @Transactional nằm
        // trên method private gọi nội bộ nên Spring bỏ qua — lỗi giữa chừng
        // để lại dữ liệu dở dang).
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            if (seedReset) {
                log.warn("app.seed.reset=true: wiping ALL hotels/rooms/room types/amenities/views/wards/provinces and re-seeding");
                wipeSeedData();
            }
            insertSeedData(data);
        });
        // Provinces/wards changed -> drop the Redis copies (they survive app restarts).
        locationService.evictAll();
        log.info("Seeded {} provinces, {} room types, {} amenities, {} views from seed/hotels-rooms.json",
                data.provinces.size(), data.roomTypes.size(), data.amenities.size(), data.views.size());
    }

    private void insertSeedData(SeedData data) {

        // Tên ward KHÔNG duy nhất toàn quốc (245/2994 tên bị trùng giữa các
        // tỉnh khác nhau, vd. nhiều tỉnh cùng có "Phường Việt Hưng") — phải
        // khoá theo cặp (tên tỉnh, tên ward), không phải chỉ tên ward, nếu
        // không sẽ tra nhầm sang ward của tỉnh khác.
        //
        // id của Province/Ward giờ là MÃ HÀNH CHÍNH THẬT (code, vd. "01",
        // "00004" — nguồn vn-provinces-wards.json), gán thẳng qua setId thay
        // vì để DB tự tăng — theo đúng yêu cầu "không dùng id increment với
        // provinces/ward". Province/Ward.id đổi từ Long (@GeneratedValue)
        // sang String (assigned identifier, không @GeneratedValue nữa).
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

        // RoomType giờ thuộc từng hotel (room_types.hotel_id NOT NULL) nên KHÔNG
        // còn seed loại phòng dùng chung ở đây — data.roomTypes chỉ còn là danh
        // sách nhãn, HotelSeedDevService tự tạo RoomType riêng cho từng hotel.

        // Tiện nghi trong file seed là tiện nghi trong phòng -> scope ROOM.
        Map<String, Amenities> amenitiesByName = new HashMap<>();
        for (String name : data.amenities) {
            // Skip existing rows: provinces can be wiped while amenities/views
            // stay, and a duplicate here used to abort startup.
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
        // Tiện nghi chung của khách sạn (scope HOTEL) — để manager có sẵn danh
        // sách gán qua PUT /api/manager/hotel/amenities.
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

    // Xoá sạch dữ liệu seed cũ trước khi seed lại đầy đủ — CHỈ xoá đúng những
    // gì StartupRunner tự tạo ra (hotel/room/amenity/view/ward/
    // province + các user "owner" tổng hợp có email bắt đầu bằng
    // "seed.owner"), TUYỆT ĐỐI không đụng tới admin@gmail.com/
    // utkim113@gmail.com hay bất kỳ dữ liệu nào khác không do hàm này tạo.
    // Xoá theo đúng thứ tự phụ thuộc khoá ngoại (con trước, cha sau) —
    // roomRepository.deleteAll()/hotelRepository.deleteAll() tự dọn cả các
    // bảng trung gian ManyToMany (room_views, hotel_amenities, user_roles) và
    // loại phòng (Hotel.roomTypes cascade, kéo theo room_type_amenities/ảnh)
    // vì Hibernate luôn dọn liên kết trước khi xoá entity sở hữu liên kết đó.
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

    // Chuyển tên tiếng Việt có dấu thành slug ASCII đơn giản dùng làm icon
    // (vd. "Wifi miễn phí" -> "wifi-mien-phi") — chỉ là placeholder hiển
    // thị, không có ý nghĩa nghiệp vụ nào khác.
    private String slugify(String vietnameseName) {
        String noDiacritics = Normalizer.normalize(vietnameseName, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        return noDiacritics.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
    }

    // ---- DTO nội bộ chỉ để đọc resources/seed/hotels-rooms.json, không dùng
    // ở nơi khác trong app. Field public để Jackson tự nhận diện lúc
    // deserialize (mặc định Jackson chỉ tự phát hiện field public). ----
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class SeedData {
        public List<SeedProvince> provinces;
        public List<SeedRoomType> roomTypes;
        public List<String> amenities;
        public List<String> views;
    }

    private static class SeedProvince {
        // code = mã hành chính VN thật (nguồn: vn-provinces-wards.json, vd.
        // "01" = Hà Nội) — dùng THẲNG làm Province.id, không để DB tự tăng
        // nữa (xem seedHotelsAndRooms). Đã tự cross-reference & ghi thêm field
        // này vào hotels-rooms.json từ file gốc chỉ có tên, không phải bịa.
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
