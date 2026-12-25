package com.Mini_OTA.rebuild.service.dev;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.repository.AmenityRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Profile("dev")
public class RoomTypeSeedDevService {
    private static final BigDecimal PRICE_STEP = BigDecimal.valueOf(50_000);

    private record Template(String name, long basePrice, int capacity, boolean allowSmoking, boolean allowPets,
                            boolean cancellationPolicy, int amenityCount, String description) {
    }

    private static final List<Template> TEMPLATES = List.of(
            new Template("Standard", 800_000, 2, false, false, false, 3,
                    "Phòng tiêu chuẩn 22m², 1 giường đôi, phòng tắm riêng, phù hợp cho 2 khách."),
            new Template("Deluxe", 1_500_000, 2, false, false, true, 5,
                    "Phòng Deluxe 32m², giường king, cửa sổ lớn, khu vực làm việc riêng; miễn phí huỷ."),
            new Template("Suite", 3_000_000, 4, false, true, true, 8,
                    "Phòng Suite 55m², phòng khách riêng, 2 giường lớn, bồn tắm; cho phép mang thú cưng, miễn phí huỷ."));

    private final HotelRepository hotelRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final AmenityRepository amenityRepository;
    private final EntityManager entityManager;
    private final RoomService roomService;

    public RoomTypeSeedDevService(HotelRepository hotelRepository, RoomTypeRepository roomTypeRepository,
                                  AmenityRepository amenityRepository,
                                  EntityManager entityManager, RoomService roomService) {
        this.hotelRepository = hotelRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.amenityRepository = amenityRepository;
        this.entityManager = entityManager;
        this.roomService = roomService;
    }

    public record SeedResult(int hotels, int createdRoomTypes, int skippedHotels) {
    }

    @Transactional
    public SeedResult seed() {
        Set<Long> hotelsWithTypes = new HashSet<>(this.entityManager
                .createQuery("select distinct rt.hotel.id from RoomType rt", Long.class)
                .getResultList());

        List<Amenities> roomAmenities = new ArrayList<>(this.amenityRepository.findByScope(AmenityScope.ROOM));
        roomAmenities.sort(Comparator.comparing(Amenities::getId));

        int hotels = 0;
        int created = 0;
        int skipped = 0;
        for (Hotel hotel : this.hotelRepository.findAll()) {
            if (hotelsWithTypes.contains(hotel.getId())) {
                skipped++;
                continue;
            }
            List<RoomType> roomTypes = new ArrayList<>();
            for (Template t : TEMPLATES) {
                roomTypes.add(toRoomType(t, hotel, roomAmenities));
            }
            this.roomTypeRepository.saveAll(roomTypes);
            this.roomService.recalculateAveragePrice(hotel.getId());
            created += roomTypes.size();
            hotels++;
        }
        return new SeedResult(hotels, created, skipped);
    }

    private static RoomType toRoomType(Template t, Hotel hotel, List<Amenities> roomAmenities) {
        RoomType rt = new RoomType();
        rt.setName(t.name());
        rt.setPrice(BigDecimal.valueOf(t.basePrice()).add(PRICE_STEP.multiply(BigDecimal.valueOf(hotel.getId() % 5))));
        rt.setCapacity(t.capacity());
        rt.setAllowSmoking(t.allowSmoking());
        rt.setAllowPets(t.allowPets());
        rt.setCancellationPolicy(t.cancellationPolicy());
        rt.setDescription(t.description());
        rt.setHotel(hotel);

        String seed = "h" + hotel.getId() + "-" + t.name().toLowerCase();
        rt.setThumbnail("https://picsum.photos/seed/" + seed + "/640/420");

        rt.getAmenities().addAll(roomAmenities.subList(0, Math.min(t.amenityCount(), roomAmenities.size())));
        return rt;
    }
}
