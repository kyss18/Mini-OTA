package com.Mini_OTA.rebuild.service.dev;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.RoomTypeImage;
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

// Dev-only, 1 click: tạo 3 loại phòng mẫu (Standard / Deluxe / Suite) cho MỌI
// hotel chưa có loại phòng nào. KHÔNG tạo phòng vật lý (Room) — manager tự
// thêm phòng sau qua /api/manager/rooms.
//
// Giá cố định theo loại, cộng thêm 0..4 x 50.000đ tuỳ theo hotel id (hotelId % 5)
// -> mỗi hotel hơi khác nhau nhưng gọi lại vẫn ra cùng 1 kết quả.
// Tiện nghi: lấy các tiện nghi scope ROOM theo id tăng dần, loại càng cao gắn
// càng nhiều (3 / 5 / 8). Chưa có tiện nghi ROOM nào thì để trống.
//
// Gọi lại an toàn: hotel đã có >= 1 loại phòng bị bỏ qua -> lần 2 tạo 0.
// averagePrice của hotel được tính lại bằng RoomService.recalculateAveragePrice.
@Service
@Profile("dev")
public class RoomTypeSeedDevService {
    private static final BigDecimal PRICE_STEP = BigDecimal.valueOf(50_000);

    // Mẫu cho từng loại phòng: tên, giá gốc (VND), sức chứa, hút thuốc, thú
    // cưng, cho huỷ miễn phí, số tiện nghi, mô tả.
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
    private final RoomService roomService;
    private final EntityManager entityManager;

    public RoomTypeSeedDevService(HotelRepository hotelRepository, RoomTypeRepository roomTypeRepository,
                                  AmenityRepository amenityRepository, RoomService roomService,
                                  EntityManager entityManager) {
        this.hotelRepository = hotelRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.amenityRepository = amenityRepository;
        this.roomService = roomService;
        this.entityManager = entityManager;
    }

    // hotels = số hotel được thêm loại phòng, createdRoomTypes = số loại phòng
    // tạo mới, skippedHotels = số hotel đã có loại phòng nên bỏ qua.
    public record SeedResult(int hotels, int createdRoomTypes, int skippedHotels) {
    }

    @Transactional
    public SeedResult seed() {
        // Id các hotel đã có ít nhất 1 loại phòng — 1 query thay vì đếm từng hotel.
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
            // cascade ALL trên images -> ảnh được lưu cùng loại phòng.
            this.roomTypeRepository.saveAll(roomTypes);
            created += roomTypes.size();
            hotels++;
            // Query AVG chạy sau khi Hibernate tự flush các RoomType vừa tạo.
            this.roomService.recalculateAveragePrice(hotel.getId());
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

        // picsum seed cố định theo hotel + loại -> ảnh ổn định giữa các lần chạy.
        String seed = "h" + hotel.getId() + "-" + t.name().toLowerCase();
        rt.setThumbnail("https://picsum.photos/seed/" + seed + "/640/420");
        for (int i = 1; i <= 2; i++) {
            RoomTypeImage image = new RoomTypeImage();
            image.setImage("https://picsum.photos/seed/" + seed + "-" + i + "/640/420");
            image.setRoomType(rt);
            rt.getImages().add(image);
        }

        rt.getAmenities().addAll(roomAmenities.subList(0, Math.min(t.amenityCount(), roomAmenities.size())));
        return rt;
    }
}
