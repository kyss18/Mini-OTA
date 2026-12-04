package com.Mini_OTA.rebuild.service.dev;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.RoomTypeImage;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.domain.Ward;
import com.Mini_OTA.rebuild.repository.AmenityRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.repository.ViewRepository;
import com.Mini_OTA.rebuild.repository.WardRepository;
import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

// Dev-only one-click seed: creates the 100 real hotels from
// resources/seed/hotels-rooms.json ("hotels" array) plus the Vietnamese-named
// hotels (accented names, e.g. "Khách sạn Hồ Gươm") from
// resources/seed/hotels-vi.json, each with its own room types (one per
// roomTypeLabel: AVG price, MAX capacity, other fields from the first room),
// its physical rooms (roomNumber derived from the room name) and one fake
// ROLE_OWNER user who owns it (User.hotel).
//
// Owner N (N = position in its JSON file, from 1):
//   email    seed.owner{N}@miniota.local      (hotels-rooms.json)
//            seed.vi.owner{N}@miniota.local   (hotels-vi.json)
//   password 123456
//
// deleteVietnamese() removes only the hotels-vi.json hotels, found through
// their seed.vi.owner emails.
//
// Safe to call again: a hotel whose owner email already exists is skipped.
// Needs the reference data (provinces, wards, amenities, views)
// that StartupRunner seeds on startup. Each new hotel is indexed into
// Elasticsearch after commit (same event as the other dev endpoints).
@Service
@Profile("dev")
public class HotelSeedDevService {
    private static final String SEED_FILE = "seed/hotels-rooms.json";
    private static final String OWNER_EMAIL = "seed.owner%d@miniota.local";
    private static final String VI_SEED_FILE = "seed/hotels-vi.json";
    private static final String VI_OWNER_EMAIL_PREFIX = "seed.vi.owner";
    private static final String VI_OWNER_EMAIL = VI_OWNER_EMAIL_PREFIX + "%d@miniota.local";
    private static final String OWNER_PASSWORD = "123456";
    private static final String OWNER_ROLE = "ROLE_OWNER";

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final WardRepository wardRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final AmenityRepository amenityRepository;
    private final ViewRepository viewRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;
    private final HotelDevService hotelDevService;

    public HotelSeedDevService(HotelRepository hotelRepository, RoomRepository roomRepository,
                               WardRepository wardRepository, RoomTypeRepository roomTypeRepository,
                               AmenityRepository amenityRepository, ViewRepository viewRepository,
                               UserRepository userRepository, RoleRepository roleRepository,
                               PasswordEncoder passwordEncoder, ApplicationEventPublisher eventPublisher,
                               HotelDevService hotelDevService) {
        this.hotelRepository = hotelRepository;
        this.roomRepository = roomRepository;
        this.wardRepository = wardRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.amenityRepository = amenityRepository;
        this.viewRepository = viewRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
        this.hotelDevService = hotelDevService;
    }

    // createdHotels / createdRooms / skipped* count both files;
    // createdVietnameseHotels is the part of createdHotels from hotels-vi.json.
    public record SeedResult(int createdHotels, int createdVietnameseHotels, int createdRoomTypes, int createdRooms,
                             int skippedExisting, int skippedNoWard,
                             String ownerEmailPattern, String vietnameseOwnerEmailPattern, String ownerPassword) {
    }

    public record DeleteResult(int deletedHotels) {
    }

    @Transactional
    public SeedResult seed() throws IOException {
        Counts main = seedFile(SEED_FILE, OWNER_EMAIL);
        Counts vi = seedFile(VI_SEED_FILE, VI_OWNER_EMAIL);
        return new SeedResult(main.createdHotels + vi.createdHotels, vi.createdHotels,
                main.createdRoomTypes + vi.createdRoomTypes,
                main.createdRooms + vi.createdRooms,
                main.skippedExisting + vi.skippedExisting, main.skippedNoWard + vi.skippedNoWard,
                OWNER_EMAIL.replace("%d", "{N}"), VI_OWNER_EMAIL.replace("%d", "{N}"), OWNER_PASSWORD);
    }

    // Deletes every hotel seeded from hotels-vi.json (rooms, media, owner and
    // Elasticsearch document go with it, same as DELETE /api/v1/dev/hotel/{id}).
    // Safe to call again: nothing left -> deletedHotels 0.
    @Transactional(rollbackFor = Exception.class)
    public DeleteResult deleteVietnamese() throws NotFound {
        List<Long> hotelIds = this.userRepository.findByEmailStartingWith(VI_OWNER_EMAIL_PREFIX).stream()
                .map(User::getHotel)
                .filter(Objects::nonNull)
                .map(Hotel::getId)
                .distinct()
                .toList();
        for (Long id : hotelIds) {
            this.hotelDevService.delete(id);
        }
        return new DeleteResult(hotelIds.size());
    }

    private static final class Counts {
        int createdHotels, createdRoomTypes, createdRooms, skippedExisting, skippedNoWard;
    }

    private Counts seedFile(String file, String ownerEmail) throws IOException {
        SeedData data;
        try (InputStream is = new ClassPathResource(file).getInputStream()) {
            data = new ObjectMapper().readValue(is, SeedData.class);
        }

        Role ownerRole = this.roleRepository.findByRoleName(OWNER_ROLE)
                .orElseThrow(() -> new IllegalStateException(OWNER_ROLE + " not found"));
        // Ward names repeat across provinces, so key by (province name, ward name).
        Map<String, Ward> wards = this.wardRepository.findAll().stream()
                .collect(Collectors.toMap(w -> w.getProvince().getName() + "||" + w.getName(),
                        Function.identity(), (a, b) -> a));
        // Chỉ tiện nghi trong phòng (scope ROOM) gán được cho RoomType.
        Map<String, Amenities> amenities = this.amenityRepository.findByScope(AmenityScope.ROOM).stream()
                .collect(Collectors.toMap(Amenities::getName, Function.identity(), (a, b) -> a));
        Map<String, View> views = this.viewRepository.findAll().stream()
                .collect(Collectors.toMap(View::getName, Function.identity(), (a, b) -> a));
        String encodedPassword = this.passwordEncoder.encode(OWNER_PASSWORD);

        Counts counts = new Counts();
        for (int i = 0; i < data.hotels.size(); i++) {
            SeedHotel h = data.hotels.get(i);
            String email = String.format(ownerEmail, i + 1);
            if (this.userRepository.existsByEmail(email)) {
                counts.skippedExisting++;
                continue;
            }
            Ward ward = wards.get(h.provinceName + "||" + h.wardName);
            if (ward == null) {
                counts.skippedNoWard++;
                continue;
            }

            Hotel hotel = new Hotel();
            hotel.setName(h.name);
            hotel.setAddress(h.address);
            hotel.setImage(h.image);
            hotel.setLatitude(h.latitude);
            hotel.setLongitude(h.longitude);
            hotel.setWard(ward);
            hotel = this.hotelRepository.save(hotel);

            List<SeedRoom> seedRooms = h.rooms == null ? List.of() : h.rooms;
            Map<String, RoomType> roomTypes = toRoomTypes(seedRooms, hotel, amenities);
            this.roomTypeRepository.saveAll(roomTypes.values());
            counts.createdRoomTypes += roomTypes.size();

            List<Room> rooms = new ArrayList<>();
            Set<String> usedNumbers = new HashSet<>();
            for (int k = 0; k < seedRooms.size(); k++) {
                SeedRoom r = seedRooms.get(k);
                RoomType roomType = roomTypes.get(roomTypeKey(r));
                rooms.add(toRoom(r, k + 1, hotel, roomType, views, usedNumbers));
            }
            this.roomRepository.saveAll(rooms);
            counts.createdRooms += rooms.size();
            hotel.setAveragePrice(averagePrice(roomTypes.values()));
            hotel = this.hotelRepository.save(hotel);

            User owner = new User();
            owner.setEmail(email);
            owner.setFullName("Owner of " + h.name);
            owner.setPassword(encodedPassword);
            owner.setRoleEntity(ownerRole);
            owner.setHotel(hotel);
            this.userRepository.save(owner);

            // Indexed into Elasticsearch after commit.
            this.eventPublisher.publishEvent(HotelsDocuments.from(hotel));
            counts.createdHotels++;
        }
        return counts;
    }

    // roomTypeLabel trống -> gom chung vào "Standard".
    private static String roomTypeKey(SeedRoom r) {
        return r.roomTypeLabel == null || r.roomTypeLabel.isBlank() ? "Standard" : r.roomTypeLabel.trim();
    }

    // 1 RoomType cho mỗi (hotel, roomTypeLabel): price = AVG giá các phòng
    // cùng nhãn, capacity = MAX, các field còn lại lấy từ phòng ĐẦU TIÊN của
    // nhãn đó; tiện nghi = hợp tiện nghi (scope ROOM) của các phòng cùng nhãn.
    // Tên tiện nghi không phải tiện nghi (vd. "View biển") là view -> gán ở Room.
    private static Map<String, RoomType> toRoomTypes(List<SeedRoom> seedRooms, Hotel hotel,
                                                     Map<String, Amenities> amenities) {
        Map<String, List<SeedRoom>> byLabel = new LinkedHashMap<>();
        for (SeedRoom r : seedRooms) {
            byLabel.computeIfAbsent(roomTypeKey(r), k -> new ArrayList<>()).add(r);
        }
        Map<String, RoomType> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<SeedRoom>> entry : byLabel.entrySet()) {
            List<SeedRoom> group = entry.getValue();
            SeedRoom first = group.get(0);
            BigDecimal sum = group.stream().map(r -> BigDecimal.valueOf(r.price)).reduce(BigDecimal.ZERO, BigDecimal::add);

            RoomType roomType = new RoomType();
            roomType.setHotel(hotel);
            roomType.setName(entry.getKey());
            roomType.setPrice(sum.divide(BigDecimal.valueOf(group.size()), 2, RoundingMode.HALF_UP));
            roomType.setCapacity(Math.max(1, group.stream().mapToInt(r -> r.capacity).max().orElse(1)));
            roomType.setAllowSmoking(first.allowSmoking);
            roomType.setAllowPets(first.allowPets);
            roomType.setCancellationPolicy(first.cancellationPolicy);
            roomType.setDescription(truncate(first.description, 2000));
            roomType.setThumbnail(truncate(first.thumbnail, 500));
            for (SeedRoom r : group) {
                for (String name : r.amenities == null ? List.<String>of() : r.amenities) {
                    Amenities amenity = amenities.get(name);
                    if (amenity != null) {
                        roomType.getAmenities().add(amenity);
                    }
                }
                // Thumbnail của từng phòng cùng nhãn thành ảnh của loại phòng.
                if (r.thumbnail != null && !r.thumbnail.isBlank() && roomType.getImages().size() < 20
                        && roomType.getImages().stream().noneMatch(i -> i.getImage().equals(r.thumbnail))) {
                    RoomTypeImage image = new RoomTypeImage();
                    image.setImage(truncate(r.thumbnail, 500));
                    image.setRoomType(roomType);
                    roomType.getImages().add(image);
                }
            }
            result.put(entry.getKey(), roomType);
        }
        return result;
    }

    // Phòng vật lý: roomNumber lấy từ tên phòng trong JSON, lọc còn
    // [A-Za-z0-9-] (bỏ dấu tiếng Việt, khoảng trắng -> '-'), tối đa 20 ký tự,
    // duy nhất trong hotel (so không phân biệt hoa thường như collation MySQL);
    // rỗng hoặc trùng -> dùng số thứ tự "R<index>".
    private static Room toRoom(SeedRoom r, int index, Hotel hotel, RoomType roomType,
                               Map<String, View> views, Set<String> usedNumbers) {
        Room room = new Room();
        room.setRoomNumber(uniqueRoomNumber(r.name, index, usedNumbers));
        room.setFloor(1);
        room.setStatus(RoomStatus.AVAILABLE);
        room.setRoomType(roomType);
        room.setHotel(hotel);

        Set<View> roomViews = new HashSet<>();
        for (String name : r.amenities == null ? List.<String>of() : r.amenities) {
            if (views.containsKey(name)) {
                roomViews.add(views.get(name));
            }
        }
        room.setViews(roomViews);
        return room;
    }

    private static String uniqueRoomNumber(String name, int index, Set<String> usedNumbers) {
        String candidate = sanitizeRoomNumber(name);
        if (candidate.isEmpty() || !usedNumbers.add(candidate.toUpperCase(Locale.ROOT))) {
            int counter = index;
            do {
                candidate = "R" + counter++;
            } while (!usedNumbers.add(candidate.toUpperCase(Locale.ROOT)));
        }
        return candidate;
    }

    private static String sanitizeRoomNumber(String name) {
        if (name == null) {
            return "";
        }
        String ascii = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        String cleaned = ascii.trim()
                .replaceAll("\\s+", "-")
                .replaceAll("[^A-Za-z0-9-]", "")
                .replaceAll("-{2,}", "-")
                .replaceAll("(^-+|-+$)", "");
        if (cleaned.length() > 20) {
            cleaned = cleaned.substring(0, 20).replaceAll("-+$", "");
        }
        return cleaned;
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    // Same value RoomService.recalculateAveragePrice would store (AVG RoomType.price);
    // null when the hotel has no room type.
    private static BigDecimal averagePrice(Collection<RoomType> roomTypes) {
        if (roomTypes.isEmpty()) {
            return null;
        }
        BigDecimal sum = roomTypes.stream().map(RoomType::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(roomTypes.size()), 2, RoundingMode.HALF_UP);
    }

    // ---- Shape of resources/seed/hotels-rooms.json (only the parts used here) ----
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class SeedData {
        public List<SeedHotel> hotels;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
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

    @JsonIgnoreProperties(ignoreUnknown = true)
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
}
