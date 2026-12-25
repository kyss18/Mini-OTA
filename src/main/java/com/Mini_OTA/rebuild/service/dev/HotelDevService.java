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
        Hotel saved = this.hotelRepository.save(toHotel(dto));
        HotelsDocuments doc = HotelsDocuments.from(saved);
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
        this.eventPublisher.publishEvent(HotelsDocuments.from(saved));
        return saved;
    }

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
        if (this.roomRepository.countBookingsByHotelId(id) > 0) {
            throw new Confict("Hotel has bookings and cannot be deleted");
        }
        this.roomService.deleteRoomsOfHotel(id);
        this.hotelRepository.deleteById(id);
        this.eventPublisher.publishEvent(new HotelDeletedEvent(String.valueOf(id)));
    }

    public record DeleteAllResult(int deletedHotels, long deletedRooms, long deletedBookings,
                                  long deletedDiscounts, int deletedUsers) {
    }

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
            this.roomService.deleteRoomsOfHotel(hotel.getId());
            this.hotelRepository.delete(hotel);
            this.eventPublisher.publishEvent(new HotelDeletedEvent(String.valueOf(hotel.getId())));
        }
        this.hotelRepository.flush();
        return new DeleteAllResult(hotels.size(), rooms, bookings, discounts, users);
    }

    @Transactional(readOnly = true)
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
