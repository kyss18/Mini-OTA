package com.Mini_OTA.rebuild.service.dev;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

// Dev-only one-click seed: creates the 100 real hotels from
// resources/seed/hotels-rooms.json ("hotels" array) plus the Vietnamese-named
// hotels (accented names, e.g. "Khách sạn Hồ Gươm") from
// resources/seed/hotels-vi.json, each with all its rooms and one fake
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
// Needs the reference data (provinces, wards, room types, amenities, views)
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
    public record SeedResult(int createdHotels, int createdVietnameseHotels, int createdRooms,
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
        int createdHotels, createdRooms, skippedExisting, skippedNoWard;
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
        Map<String, RoomType> roomTypes = this.roomTypeRepository.findAll().stream()
                .collect(Collectors.toMap(RoomType::getRoomTypeName, Function.identity(), (a, b) -> a));
        Map<String, Amenities> amenities = this.amenityRepository.findAll().stream()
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

            List<Room> rooms = new ArrayList<>();
            for (SeedRoom r : h.rooms == null ? List.<SeedRoom>of() : h.rooms) {
                rooms.add(toRoom(r, hotel, roomTypes, amenities, views));
            }
            this.roomRepository.saveAll(rooms);
            counts.createdRooms += rooms.size();
            hotel.setAveragePrice(averagePrice(rooms));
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

    // Amenity names that are not amenities (e.g. "View biển") are views.
    private static Room toRoom(SeedRoom r, Hotel hotel, Map<String, RoomType> roomTypes,
                               Map<String, Amenities> amenities, Map<String, View> views) {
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
        room.setRoomType(roomTypes.get(r.roomTypeLabel));

        List<Amenities> roomAmenities = new ArrayList<>();
        List<View> roomViews = new ArrayList<>();
        for (String name : r.amenities == null ? List.<String>of() : r.amenities) {
            if (amenities.containsKey(name)) {
                roomAmenities.add(amenities.get(name));
            } else if (views.containsKey(name)) {
                roomViews.add(views.get(name));
            }
        }
        room.setAmenities(roomAmenities);
        room.setViews(roomViews);
        return room;
    }

    // Same value RoomService.recalculateAveragePrice would store; null when no rooms.
    private static BigDecimal averagePrice(List<Room> rooms) {
        if (rooms.isEmpty()) {
            return null;
        }
        BigDecimal sum = rooms.stream().map(Room::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(rooms.size()), 2, RoundingMode.HALF_UP);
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
