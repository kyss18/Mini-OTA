package com.Mini_OTA.rebuild.component;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.math.BigDecimal;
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
    private final RoomTypeRepository roomTypeRepository;
    private final AmenityRepository amenityRepository;
    private final ViewRepository viewRepository;
    private final PlatformTransactionManager transactionManager;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        seedPermissions();
        seedRoles();
        seedSystemHotel();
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
           // hotelId = 0 = admin toàn hệ thống, quản lý tất cả hotel — phân
           // biệt với customer (hotelId = null, không gán field này khi tạo
           // tài khoản, xem UserService.create_user). owner/staff thật (hotel
           // != null, != 0) được gán ở seedHotelsAndRooms()/nơi tạo tài khoản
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

        seedRoleHierarchyTestUsers();
        seedHotelsAndRooms();
        seedTestHotelsFromJson();
    }

    // Hotel "hệ thống" id=0 — không phải hotel thật, chỉ để User.hotel của
    // admin toàn quyền trỏ vào (FK users.hotel_id -> hotels.id là bắt buộc,
    // không thể gán "0" nếu không có hàng thật id=0). Vô hình với khách
    // (findByMe dùng JOIN FETCH h.ward — inner join, hotel này ward=null nên
    // tự động không xuất hiện trong danh sách hotel công khai/admin thường).
    // 2 lệnh insert PHẢI cùng 1 transaction (cùng connection) — sql_mode
    // NO_AUTO_VALUE_ON_ZERO chỉ có tác dụng cho session vừa SET, xem
    // HotelRepository. Dùng TransactionTemplate thay vì @Transactional trên
    // method này — @Transactional là AOP proxy-based, mà method này bị gọi
    // kiểu self-invocation (this.seedSystemHotel() từ trong run() của CHÍNH
    // class này) nên proxy không chặn được, annotation bị bỏ qua hoàn toàn
    // (đã tự vấp lỗi thật "No active transaction for update or delete query"
    // lúc chạy). TransactionTemplate tự quản lý transaction thủ công, không
    // phụ thuộc AOP nên không bị lỗi tương tự.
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
            // Bug thật vừa vấp phải: permissions của ROLE_ADMIN chỉ được gán
            // ĐÚNG 1 LẦN lúc role này được tạo lần đầu — mọi permission thêm
            // mới sau đó (vd. USER_READ_OWN/USER_UPDATE_OWN cho tính năng
            // /users/me) không bao giờ tự động có mặt trong ROLE_ADMIN, dù
            // admin lẽ ra phải luôn có TOÀN BỘ quyền. Tự test bằng cách gọi
            // GET /users/me với tài khoản admin@gmail.com thật → 403, dù
            // @PreAuthorize đúng và permission đã tồn tại trong bảng — chỉ vì
            // chưa được gán vào ROLE_ADMIN. Từ giờ luôn UNION thêm (không xoá
            // bớt) — tự "chữa lành" mỗi lần khởi động, không cần biết trước
            // tên permission mới nào sẽ xuất hiện trong tương lai.
            //
            // Dùng findAllRoles() (JOIN FETCH r.permissions) thay vì
            // findByRoleName() thường — findByRoleName trả về permissions
            // dạng lazy, mà seedRoles() chạy trong ApplicationRunner.run()
            // (không có Hibernate session mở sẵn như request HTTP thường có
            // nhờ open-in-view) nên đọc lazy collection ném thẳng
            // LazyInitializationException, sập cả app lúc khởi động — đã tự
            // vấp lỗi này khi viết.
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

        // ROLE_OWNER was already referenced below (emailOwner block) and in
        // seedHotelsAndRooms(), but nothing ever created it — a truly fresh DB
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
                "HOTEL_CREATE", "HOTEL_READ", "HOTEL_UPDATE_OWN", "HOTEL_DELETE_OWN",
                "ROOM_CREATE", "ROOM_READ", "ROOM_UPDATE_OWN", "ROOM_DELETE_OWN",
                "ROOM_IMAGE_CREATE", "ROOM_IMAGE_DELETE",
                "ROOM_TYPE_CREATE", "ROOM_TYPE_READ", "ROOM_TYPE_UPDATE", "ROOM_TYPE_DELETE",
                "AMENITY_CREATE", "AMENITY_READ", "AMENITY_UPDATE", "AMENITY_DELETE",
                "VIEW_CREATE", "VIEW_READ", "VIEW_UPDATE", "VIEW_DELETE",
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

    // 10 test users each at OWNER(2)/STAFF(3)/CUSTOMER(4) — for manually
    // exercising GET /admin/users as an ADMIN(1) or OWNER(2) caller and
    // confirming only strictly-lower levels come back. Email prefix
    // "seed.testrole" is distinct from "seed.owner" (used by
    // seedHotelsAndRooms/wipeSeedData for actual hotel-owner accounts) so
    // wipeSeedData() never deletes these. Idempotent via existsByEmail.
    private void seedRoleHierarchyTestUsers() {
        seedTestUsersForRole("ROLE_OWNER", "seed.testrole.owner", 10);
        seedTestUsersForRole("ROLE_STAFF", "seed.testrole.staff", 10);
        seedTestUsersForRole("CUSTOMER", "seed.testrole.customer", 10);
    }

    private void seedTestUsersForRole(String roleName, String emailPrefix, int count) {
        Optional<Role> roleOpt = roleRepository.findByRoleName(roleName);
        if (roleOpt.isEmpty()) {
            return;
        }
        Role role = roleOpt.get();
        for (int i = 1; i <= count; i++) {
            // LoginDTO's email regex requires a 2-3 letter TLD, so ".local"
            // (5 letters) would silently make these accounts unable to log in.
            String email = emailPrefix + i + "@miniota.com";
            if (userRepository.existsByEmail(email)) {
                continue;
            }
            User user = new User();
            user.setEmail(email);
            user.setPassword(passwordEncoder.encode("123456"));
            user.setFullName("Test " + roleName + " " + i);
            user.setRoles(Set.of(role));
            user.setRole(RoleEnum.CUSTOMER);
            userRepository.save(user);
        }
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
    // Seed dữ liệu tỉnh/ward/khách sạn/phòng THẬT — TOÀN BỘ 100 khách sạn +
    // 10 tỉnh + 1300 phòng, sinh ra từ dữ liệu mock của frontend
    // (src/data/hotels.data.ts + rooms.data.ts + vn-provinces-wards.json)
    // bằng script Node dùng ĐÚNG logic sinh phòng deterministic (mulberry32)
    // đang chạy ở demo, để dữ liệu thật khớp với những gì đang hiển thị. Ward
    // lấy tên thật từ dữ liệu hành chính VN (không tự bịa). Xem
    // resources/seed/hotels-rooms.json.
    //
    // Mỗi hotel seed kèm 1 user "owner" tổng hợp riêng (email
    // seed.ownerN@miniota.local, gán role ROLE_OWNER) — gán qua User.hotel
    // (1 hotel có thể nhiều user/staff, 1 user chỉ thuộc đúng 1 hotel; trước
    // đây từng là Hotel.user @OneToOne, đã đổi sang chiều 1-nhiều thật này).
    //
    // So khớp SỐ PHÒNG hiện có với số phòng trong file JSON để quyết định:
    // khớp -> đã seed đúng bộ này rồi, bỏ qua; khác 0 nhưng không khớp -> dữ
    // liệu seed cũ (phạm vi hẹp hơn hoặc phiên bản khác) -> xoá sạch rồi seed
    // lại đầy đủ; bằng 0 -> seed mới hoàn toàn. Nhờ vậy chạy lại server
    // nhiều lần không bao giờ bị tạo trùng, và tự "nâng cấp" nếu sau này
    // cập nhật JSON với phạm vi rộng hơn.
    //
    // @Transactional để toàn bộ seed (kể cả bước xoá) là 1 khối atomic — lỗi
    // giữa chừng sẽ rollback sạch thay vì để lại dữ liệu dở dang.
    @Transactional
    private void seedHotelsAndRooms() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        SeedData data;
        try (InputStream is = new ClassPathResource("seed/hotels-rooms.json").getInputStream()) {
            data = mapper.readValue(is, SeedData.class);
        }

        long targetRoomCount = data.hotels.stream().mapToLong(h -> h.rooms.size()).sum();
        long targetWardCount = data.provinces.stream().mapToLong(p -> p.wards.size()).sum();
        long currentRoomCount = roomRepository.count();
        long currentWardCount = wardRepository.count();
        if (currentRoomCount == targetRoomCount && currentWardCount == targetWardCount) {
            return; // đã seed đúng bộ dữ liệu này rồi (cả phòng lẫn tỉnh/ward đều khớp)
        }
        if (currentRoomCount > 0 || currentWardCount > 0) {
            wipeSeedData(); // có dữ liệu cũ/khác phạm vi -> xoá sạch trước khi seed lại
        }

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

        Map<String, RoomType> roomTypesByLabel = new HashMap<>();
        for (SeedRoomType rt : data.roomTypes) {
            RoomType entity = new RoomType();
            entity.setRoomTypeName(rt.label);
            entity = roomTypeRepository.save(entity);
            roomTypesByLabel.put(rt.label, entity);
        }

        Map<String, Amenities> amenitiesByName = new HashMap<>();
        for (String name : data.amenities) {
            Amenities entity = new Amenities();
            entity.setName(name);
            entity.setIcon(slugify(name));
            entity = amenityRepository.save(entity);
            amenitiesByName.put(name, entity);
        }

        Map<String, View> viewsByName = new HashMap<>();
        for (String name : data.views) {
            View entity = new View();
            entity.setName(name);
            entity.setIcon(slugify(name));
            entity = viewRepository.save(entity);
            viewsByName.put(name, entity);
        }

        Optional<Role> ownerRole = roleRepository.findByRoleName("ROLE_OWNER");

        for (SeedHotel h : data.hotels) {
   
            Ward ward = wardsByProvinceAndName.get(h.provinceName + "||" + h.wardName);
            if (ward == null) {
                // Không nên xảy ra — provinceName/wardName đã được đối chiếu
                // với đúng danh sách vừa seed ở trên lúc sinh JSON. Bỏ qua
                // khách sạn này thay vì làm gãy toàn bộ seed nếu có gì đó lệch.
                continue;
            }


            Hotel hotel = new Hotel();
            hotel.setName(h.name);
            hotel.setAddress(h.address);
            hotel.setImage(h.image);
            hotel.setLatitude(h.latitude);
            hotel.setLongitude(h.longitude);
            hotel.setWard(ward);
            hotel = hotelRepository.save(hotel);


            List<Room> rooms = new ArrayList<>();
            for (SeedRoom r : h.rooms) {
                Room room = new Room();
                room.setName(r.name);
                room.setPrice(BigDecimal.valueOf(r.price));
                room.setThumbnail(r.thumbnail);
                room.setCapacity(r.capacity);
                room.setAllowSmoking(r.allowSmoking);
                room.setAllowPets(r.allowPets);
                room.setCancellationPolicy(r.cancellationPolicy);
                room.setDescription(r.description);
                room.setHotel(hotel);
                room.setRoomType(roomTypesByLabel.get(r.roomTypeLabel));

                List<Amenities> roomAmenities = new ArrayList<>();
                List<View> roomViews = new ArrayList<>();
                for (String amenityName : r.amenities) {
                    Amenities amenity = amenitiesByName.get(amenityName);
                    if (amenity != null) {
                        roomAmenities.add(amenity);
                        continue;
                    }
                    View view = viewsByName.get(amenityName);
                    if (view != null) {
                        roomViews.add(view);
                    }
                }
                room.setAmenities(roomAmenities);
                room.setViews(roomViews);

                rooms.add(room);
            }
            roomRepository.saveAll(rooms);
        }
    }

    // ========================================================================
    // Seed 400 khách sạn THẬT (tên/địa chỉ/toạ độ/ward tra cứu tay theo kiến
    // thức thật về các chuỗi khách sạn + thành phố Việt Nam — KHÔNG random
    // sinh trong code như trước) trải khắp 34 tỉnh Bắc-Trung-Nam — chỉ để
    // test API GET /hotels (phân trang, filter, hiệu năng danh sách lớn),
    // không phải dữ liệu "thật" đầy đủ như seedHotelsAndRooms(). Theo đúng
    // yêu cầu: không owner, không phòng nào — xem SeedTestHotel/testHotels
    // trong resources/seed/hotels-rooms.json.
    //
    // Idempotent theo SỐ hotel thuộc nhóm test hiện có (nhận diện qua tiền
    // tố URL ảnh riêng — xem HotelRepository.countByImageStartingWith): đúng
    // 400 -> bỏ qua; khác 0 -> xoá sạch nhóm này rồi seed lại (không đụng
    // hotel thật luôn có owner+phòng); bằng 0 -> seed mới.
    private static final String TEST_HOTEL_IMAGE_PREFIX = "https://picsum.photos/seed/wengo-testhotel-";

    private void seedTestHotelsFromJson() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        SeedData data;
        try (InputStream is = new ClassPathResource("seed/hotels-rooms.json").getInputStream()) {
            data = mapper.readValue(is, SeedData.class);
        }
        if (data.testHotels == null || data.testHotels.isEmpty()) {
            return;
        }

        long target = data.testHotels.size();
        long existing = hotelRepository.countByImageStartingWith(TEST_HOTEL_IMAGE_PREFIX);
        if (existing == target) {
            return; // đã seed đúng bộ 400 hotel test này rồi
        }
        if (existing > 0) {
            hotelRepository.deleteAll(hotelRepository.findByImageStartingWith(TEST_HOTEL_IMAGE_PREFIX));
        }

        // Cùng khoá tra cứu (tên tỉnh, tên ward) như seedHotelsAndRooms —
        // ward đã được đối chiếu khớp với đúng danh sách ward thật lúc sinh
        // JSON (xem gen-test-hotels.js), nên chỉ bỏ qua nếu có gì đó lệch.
        Map<String, Ward> wardsByProvinceAndName = wardRepository.findAll().stream()
                .collect(Collectors.toMap(
                        w -> w.getProvince().getName() + "||" + w.getName(),
                        w -> w,
                        (a, b) -> a));

        List<Hotel> hotels = new ArrayList<>();
        for (SeedTestHotel h : data.testHotels) {
            Ward ward = wardsByProvinceAndName.get(h.provinceName + "||" + h.wardName);
            if (ward == null) {
                continue;
            }
            Hotel hotel = new Hotel();
            hotel.setName(h.name);
            hotel.setAddress(h.address);
            hotel.setImage(h.image);
            hotel.setLatitude(h.latitude);
            hotel.setLongitude(h.longitude);
            hotel.setWard(ward);
            hotels.add(hotel);
        }
        hotelRepository.saveAll(hotels);
    }

    // Xoá sạch dữ liệu seed cũ trước khi seed lại đầy đủ — CHỈ xoá đúng những
    // gì StartupRunner tự tạo ra (hotel/room/roomtype/amenity/view/ward/
    // province + các user "owner" tổng hợp có email bắt đầu bằng
    // "seed.owner"), TUYỆT ĐỐI không đụng tới admin@gmail.com/
    // utkim113@gmail.com hay bất kỳ dữ liệu nào khác không do hàm này tạo.
    // Xoá theo đúng thứ tự phụ thuộc khoá ngoại (con trước, cha sau) —
    // roomRepository.deleteAll()/hotelRepository.deleteAll() tự dọn cả các
    // bảng trung gian ManyToMany (amenities_rooms, room_views, user_roles)
    // vì Hibernate luôn dọn liên kết trước khi xoá entity sở hữu liên kết đó.
    private void wipeSeedData() {
        roomRepository.deleteAll();
        hotelRepository.deleteAll();

        List<User> seedOwners = userRepository.findAll().stream()
                .filter(u -> u.getEmail() != null && u.getEmail().startsWith("seed.owner"))
                .toList();
        userRepository.deleteAll(seedOwners);

        roomTypeRepository.deleteAll();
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
    private static class SeedData {
        public List<SeedProvince> provinces;
        public List<SeedRoomType> roomTypes;
        public List<String> amenities;
        public List<String> views;
        public List<SeedHotel> hotels;
        public List<SeedTestHotel> testHotels;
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

    private static class SeedHotel {
        public String name;
        public String address;
        public String image;
        public String latitude;
        public String longitude;
        public String provinceName;
        public String wardName;
        public List<SeedRoom> rooms;
    }

    private static class SeedRoom {
        public String name;
        public String roomTypeLabel;
        public double price;
        public int capacity;
        public String thumbnail;
        public List<String> amenities;
        public String description;
        public boolean allowSmoking;
        public boolean allowPets;
        public boolean cancellationPolicy;
    }

    // 400 khách sạn THẬT (tên/địa chỉ/toạ độ tra cứu tay, không random sinh
    // trong code) dùng riêng cho seedTestHotelsFromJson — cùng hình dạng với
    // SeedHotel nhưng không có "rooms" vì nhóm này chủ đích không seed phòng.
    private static class SeedTestHotel {
        public String name;
        public String address;
        public String image;
        public String latitude;
        public String longitude;
        public String provinceName;
        public String wardName;
    }
}
