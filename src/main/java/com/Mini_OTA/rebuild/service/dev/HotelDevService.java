package com.Mini_OTA.rebuild.service.dev;

import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.Ward;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqCreateHotelDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqUpdateHotelDTO;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.PanoramaHotspotRepository;
import com.Mini_OTA.rebuild.repository.PanoramaSceneRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.repository.WardRepository;
import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import com.Mini_OTA.rebuild.search.event.HotelDeletedEvent;
import com.Mini_OTA.rebuild.search.repository.HotelSearchRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import com.Mini_OTA.rebuild.service.MediaService;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Dev-only: create hotels with the same mapping as HotelService.create.
// The endpoints are public (no logged-in user), so hotels are created without
// an owner — the user-link step of HotelService.create is skipped.
// Each saved hotel is published as a HotelsDocuments event; Spring holds it
// until commit, then HotelSearchSyncListener indexes it into Elasticsearch.
@Service
@Profile("dev")
public class HotelDevService {
    private final HotelRepository hotelRepository;
    private final WardRepository wardRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final MediaService mediaService;
    private final HotelSearchRepository hotelSearchRepository;
    private final BookingRepository bookingRepository;
    private final DiscountRepository discountRepository;
    private final PanoramaHotspotRepository panoramaHotspotRepository;
    private final PanoramaSceneRepository panoramaSceneRepository;
    private final UserRepository userRepository;
    private final ElasticsearchOperations elasticsearchOperations;
    private final RoomService roomService;
    private static final int REINDEX_BATCH = 500;

    public HotelDevService(HotelRepository hotelRepository, WardRepository wardRepository,
                           ApplicationEventPublisher eventPublisher, RoomRepository roomRepository,
                           MediaService mediaService, HotelSearchRepository hotelSearchRepository,
                           BookingRepository bookingRepository, DiscountRepository discountRepository,
                           PanoramaHotspotRepository panoramaHotspotRepository,
                           PanoramaSceneRepository panoramaSceneRepository, UserRepository userRepository,
                           ElasticsearchOperations elasticsearchOperations, RoomTypeRepository roomTypeRepository,
                           RoomService roomService) {
        this.roomTypeRepository = roomTypeRepository;
        this.roomService = roomService;
        this.elasticsearchOperations = elasticsearchOperations;
        this.bookingRepository = bookingRepository;
        this.discountRepository = discountRepository;
        this.panoramaHotspotRepository = panoramaHotspotRepository;
        this.panoramaSceneRepository = panoramaSceneRepository;
        this.userRepository = userRepository;
        this.hotelSearchRepository = hotelSearchRepository;
        this.hotelRepository = hotelRepository;
        this.wardRepository = wardRepository;
        this.eventPublisher = eventPublisher;
        this.roomRepository = roomRepository;
        this.mediaService = mediaService;
    }

    @Transactional
    public Hotel create(ReqCreateHotelDTO dto) throws ExceptMessage {
        // 1. write to MySQL (not committed yet)
        Hotel saved = this.hotelRepository.save(toHotel(dto));
        // 2. Hotel -> HotelsDocuments
        HotelsDocuments doc = HotelsDocuments.from(saved);
        // 3. Spring holds the event until the transaction commits
        this.eventPublisher.publishEvent(doc);
        return saved;
    }

    @Transactional
    public List<Hotel> createAll(List<ReqCreateHotelDTO> dtos) throws ExceptMessage {
        List<Hotel> hotels = new ArrayList<>();
        for (ReqCreateHotelDTO dto : dtos) {
            hotels.add(toHotel(dto));
        }
        List<Hotel> saved = this.hotelRepository.saveAll(hotels);
        for (Hotel hotel : saved) {
            this.eventPublisher.publishEvent(HotelsDocuments.from(hotel));
        }
        return saved;
    }

    // Same as HotelService.update_hotel but without the owner/permission check.
    @Transactional
    public Hotel update(ReqUpdateHotelDTO dto) throws NotFound {
        List<String> errors = new ArrayList<>();
        Optional<Hotel> hotel = this.hotelRepository.findById(dto.getId());
        Optional<Ward> ward = this.wardRepository.findById(dto.getWardId());
        if (hotel.isEmpty()) {
            errors.add("Hotel not exist");
        }
        if (ward.isEmpty()) {
            errors.add("Ward not exist");
        }
        if (!errors.isEmpty()) {
            throw new NotFound(errors);
        }
        Hotel updated = hotel.get();
        if (dto.getImage() != null) {
            updated.setImage(dto.getImage());
        }
        updated.setName(dto.getName());
        updated.setAddress(dto.getAddress());
        updated.setLatitude(dto.getLatitude());
        updated.setLongitude(dto.getLongitude());
        updated.setWard(ward.get());
        Hotel saved = this.hotelRepository.save(updated);
        // Re-index after commit (same _id -> overwrite).
        this.eventPublisher.publishEvent(HotelsDocuments.from(saved));
        return saved;
    }

    // Same as HotelService.delete_hotel but without the owner/permission check:
    // removes all hotel + room media, then the hotel (rooms cascade).
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) throws NotFound {
        if (!this.hotelRepository.existsById(id)) {
            throw new NotFound("Hotel not exist");
        }
        for (Room room : this.roomRepository.findByHotel_Id(id)) {
            this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM, room.getId());
        }
        for (RoomType roomType : this.roomTypeRepository.findByHotelIdOrderByIdAsc(id)) {
            this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, roomType.getId());
        }
        this.mediaService.deleteAllOfOwner(MediaOwnerType.HOTEL, id);
        // Room.bookingRooms không còn cascade xoá lịch sử booking -> hotel còn
        // booking thì 409 (giống HotelService.delete_hotel) thay vì lỗi khoá ngoại 500.
        if (this.roomRepository.countBookingsByHotelId(id) > 0) {
            throw new Confict("Hotel has bookings and cannot be deleted");
        }
        // Phòng phải xoá TRƯỚC loại phòng (xem RoomService.deleteRoomsOfHotel).
        this.roomService.deleteRoomsOfHotel(id);
        this.hotelRepository.deleteById(id);
        // Remove from Elasticsearch after commit.
        this.eventPublisher.publishEvent(new HotelDeletedEvent(String.valueOf(id)));
    }

    public record DeleteAllResult(int deletedHotels, long deletedRooms, long deletedBookings,
                                  long deletedDiscounts, int deletedUsers) {
    }

    // Wipes EVERY hotel and everything hanging off it, in one transaction, in
    // foreign-key order:
    //   1. panorama hotspots + scenes (scene -> hotel/media, no cascade)
    //   2. hotel + room media (R2 files removed after commit)
    //   3. all bookings (every booking is for rooms; cascades booking rooms,
    //      nights, applied discounts)
    //   4. all discounts (discount -> hotel, no cascade)
    //   5. the hotels: cascades rooms (images, wishlists, reviews), hotel
    //      reviews and the users linked to the hotel (User.hotel: owners/staff,
    //      with their wishlists/reviews)
    //   6. Elasticsearch documents, after commit
    // Users without a hotel (admins, customers) are kept. Calling again -> all 0.
    @Transactional(rollbackFor = Exception.class)
    public DeleteAllResult deleteAll() {
        List<Hotel> hotels = this.hotelRepository.findAll();
        long rooms = this.roomRepository.count();
        long bookings = this.bookingRepository.count();
        long discounts = this.discountRepository.count();
        int users = (int) this.userRepository.countByHotelIsNotNull();

        this.panoramaHotspotRepository.deleteAllInBatch();
        this.panoramaSceneRepository.deleteAllInBatch();

        for (Hotel hotel : hotels) {
            for (Room room : this.roomRepository.findByHotel_Id(hotel.getId())) {
                this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM, room.getId());
            }
            for (RoomType roomType : this.roomTypeRepository.findByHotelIdOrderByIdAsc(hotel.getId())) {
                this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, roomType.getId());
            }
            this.mediaService.deleteAllOfOwner(MediaOwnerType.HOTEL, hotel.getId());
        }

        this.bookingRepository.deleteAll();
        this.bookingRepository.flush();
        this.discountRepository.deleteAll();
        this.discountRepository.flush();

        for (Hotel hotel : hotels) {
            // Phòng phải xoá TRƯỚC loại phòng (xem RoomService.deleteRoomsOfHotel).
            this.roomService.deleteRoomsOfHotel(hotel.getId());
            this.hotelRepository.delete(hotel);
            // Remove from Elasticsearch after commit.
            this.eventPublisher.publishEvent(new HotelDeletedEvent(String.valueOf(hotel.getId())));
        }
        this.hotelRepository.flush();
        return new DeleteAllResult(hotels.size(), rooms, bookings, discounts, users);
    }

    // Copies every MySQL hotel into Elasticsearch, 500 at a time. Does NOT
    // delete the index first; saving the same _id just overwrites. Runs
    // synchronously (not through the after-commit listener). Returns the count.
    @Transactional(readOnly = true)
    // Rebuilds the Elasticsearch "hotels" index from scratch: deletes it,
    // recreates it with the CURRENT settings + mapping (hotels-settings.json +
    // HotelsDocuments), then copies every MySQL hotel into it (reindexAll).
    // Needed once after a mapping/analyzer change; MySQL is only read.
    // Search returns nothing for the second or two it takes.
    public long rebuildIndex() {
        IndexOperations index = this.elasticsearchOperations.indexOps(HotelsDocuments.class);
        if (index.exists()) {
            index.delete();
        }
        index.createWithMapping();
        long count = reindexAll();
        index.refresh();
        return count;
    }

    public long reindexAll() {
        long count = 0;
        Page<Hotel> page = this.hotelRepository.findAll(PageRequest.of(0, REINDEX_BATCH, Sort.by("id")));
        while (true) {
            List<HotelsDocuments> docs = page.getContent().stream().map(HotelsDocuments::from).toList();
            if (!docs.isEmpty()) {
                this.hotelSearchRepository.saveAll(docs);
                count += docs.size();
            }
            if (!page.hasNext()) {
                return count;
            }
            page = this.hotelRepository.findAll(page.nextPageable());
        }
    }

    private Hotel toHotel(ReqCreateHotelDTO dto) throws ExceptMessage {
        Ward ward = this.wardRepository.findById(dto.getWardId())
                .orElseThrow(() -> new ExceptMessage("Ward not found: " + dto.getWardId()));
        Province province = ward.getProvince();
        Hotel hotel = new Hotel();
        hotel.setName(dto.getName());
        hotel.setAddress(dto.getAddress() + ", " + ward.getName() + ", " + province.getName());
        hotel.setLatitude(dto.getLatitude());
        hotel.setLongitude(dto.getLongitude());
        hotel.setImage(dto.getImage());
        hotel.setWard(ward);
        return hotel;
    }
}
