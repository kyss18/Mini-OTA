package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.component.HotelStorage;
import com.Mini_OTA.rebuild.domain.request.Review.CreateReviewRequest;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.service.*;
import com.Mini_OTA.rebuild.service.base.CrudService;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

// CrudServicesTest.md §11 GUARD-01..04 — inherited CRUD methods that would bypass business
// rules must be blocked. Pure Mockito (no Spring context, runs with -PunitOnly): every
// dependency is a mock and must stay untouched when the guard fires.
class CrudGuardTest {

    // ---- mocks shared by the service constructors ----
    private final RoomRepository roomRepository = mock(RoomRepository.class);
    private final HotelRepository hotelRepository = mock(HotelRepository.class);
    private final RoomTypeRepository roomTypeRepository = mock(RoomTypeRepository.class);
    private final ViewRepository viewRepository = mock(ViewRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final WishlistRepository wishlistRepository = mock(WishlistRepository.class);
    private final BookingRepository bookingRepository = mock(BookingRepository.class);
    private final BookingRoomRepository bookingRoomRepository = mock(BookingRoomRepository.class);
    private final MediaService mediaService = mock(MediaService.class);
    private final CurrentUserHotel currentUserHotel = mock(CurrentUserHotel.class);
    private final RoomCalendarService roomCalendarService = mock(RoomCalendarService.class);
    private final PanoramaSceneRepository panoramaSceneRepository = mock(PanoramaSceneRepository.class);
    private final AmenityRepository amenityRepository = mock(AmenityRepository.class);
    private final ReviewRepository reviewRepository = mock(ReviewRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final PermissionsRepository permissionsRepository = mock(PermissionsRepository.class);
    private final AuthCacheService authCacheService = mock(AuthCacheService.class);
    private final DiscountRepository discountRepository = mock(DiscountRepository.class);
    private final ProvinceRepository provinceRepository = mock(ProvinceRepository.class);
    private final HotelStorage hotelStorage = mock(HotelStorage.class);
    private final WardRepository wardRepository = mock(WardRepository.class);
    private final AuthorizeUtil authorizeUtil = mock(AuthorizeUtil.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);

    private RoomService roomService() {
        return new RoomService(roomRepository, hotelRepository, roomTypeRepository, viewRepository, userRepository,
                wishlistRepository, bookingRepository, bookingRoomRepository, mediaService, currentUserHotel, roomCalendarService,
                panoramaSceneRepository);
    }

    private void assertNoRepositoryTouched() {
        verifyNoInteractions(roomRepository, hotelRepository, roomTypeRepository, viewRepository, userRepository,
                wishlistRepository, bookingRepository, bookingRoomRepository, mediaService, currentUserHotel,
                roomCalendarService, amenityRepository, reviewRepository, roleRepository, permissionsRepository,
                authCacheService, discountRepository, wardRepository, eventPublisher);
    }

    @Test
    void GUARD_01_roomService_deleteById_blocked() {
        RoomService service = roomService();
        assertThrows(UnsupportedOperationException.class, () -> service.delete(1L));
        // also through the generic interface a controller could hold
        CrudService<Long, ?, ?, ?, ?> generic = service;
        assertThrows(UnsupportedOperationException.class, () -> generic.delete(1L));
        assertNoRepositoryTouched();
    }

    @Test
    void GUARD_02_amenityAndView_deleteById_blocked() {
        AmenityService amenity = new AmenityService(amenityRepository, hotelRepository, currentUserHotel);
        ViewService view = new ViewService(viewRepository);
        assertThrows(UnsupportedOperationException.class, () -> amenity.delete(1L));
        assertThrows(UnsupportedOperationException.class, () -> view.delete(1L));
        assertNoRepositoryTouched();
    }

    @Test
    void GUARD_03_reviewService_create_blocked() {
        ReviewService service = new ReviewService(reviewRepository, hotelRepository, userRepository, roomRepository);
        CreateReviewRequest req = new CreateReviewRequest();
        req.setRating(5);
        req.setComment("no hotel / room id");
        assertThrows(UnsupportedOperationException.class, () -> service.create(req));
        assertNoRepositoryTouched();
    }

    @Test
    void GUARD_04_findAllPageable_blockedWhereHotelOrLevelFilteringIsNeeded() {
        Map<String, CrudService<Long, ?, ?, ?, ?>> services = new LinkedHashMap<>();
        RoomService room = roomService();
        services.put("RoomTypeService", new RoomTypeService(roomTypeRepository, roomRepository, amenityRepository,
                hotelRepository, room, mediaService, currentUserHotel));
        services.put("RoleService", new RoleService(roleRepository, permissionsRepository, userRepository, authCacheService));
        services.put("DiscountService", new DiscountService(discountRepository, roomRepository, userRepository, hotelRepository));
        services.put("UserService", new UserService(userRepository, roleRepository, hotelRepository, authCacheService));
        services.put("HotelService", new HotelService(hotelRepository, provinceRepository, hotelStorage, wardRepository,
                userRepository, authorizeUtil, roomRepository, roomTypeRepository, room, mediaService, eventPublisher));
        services.put("RoomService", room);
        services.put("ReviewService", new ReviewService(reviewRepository, hotelRepository, userRepository, roomRepository));

        Pageable pageable = PageRequest.of(0, 20);
        services.forEach((name, service) ->
                assertThrows(UnsupportedOperationException.class, () -> service.findAll(pageable),
                        name + ".findAll(Pageable) must be blocked"));
        assertNoRepositoryTouched();
    }
}
