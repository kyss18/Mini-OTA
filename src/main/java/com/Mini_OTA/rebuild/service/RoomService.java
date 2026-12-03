package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.component.HotelStorage;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqDelRoomAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUnavailableRangesDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUpdateRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTo;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomPaginate;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomUnavailableRange;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResUnavailableRange;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import jakarta.transaction.Transactional;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;


import java.time.LocalDate;
import java.time.LocalDateTime;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class RoomService {
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final FileService fileService;
    private final AmenityRepository amenityRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final ViewRepository viewRepository;
    private final DiscountRepository discountRepository;
    private final AuthorizeUtil authorizeUtil;
    private final UserRepository userRepository;
    private final WishlistRepository wishlistRepository;
    private final BookingRepository bookingRepository;
    private final BookingRoomRepository bookingRoomRepository;
    private final MediaService mediaService;


    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository, FileService fileService, AmenityRepository amenityRepository,
                       RoomTypeRepository roomTypeRepository, ViewRepository viewRepository, DiscountRepository discountRepository, AuthorizeUtil authorizeUtil,
                       UserRepository userRepository, WishlistRepository wishlistRepository, BookingRepository bookingRepository,
                       BookingRoomRepository bookingRoomRepository, MediaService mediaService) {
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
        this.fileService = fileService;
        this.amenityRepository = amenityRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.viewRepository = viewRepository;
        this.discountRepository = discountRepository;

        this.authorizeUtil = authorizeUtil;
        this.userRepository = userRepository;
        this.wishlistRepository = wishlistRepository;
        this.bookingRepository = bookingRepository;
        this.bookingRoomRepository = bookingRoomRepository;
        this.mediaService = mediaService;
    }
//before create room check if hotel exits in this user first

    public Room create_room(ReqCreateRoomDTO reqCreateRoomDTO)throws ExceptionMessageArrayList,Forbidden {
        Long roomTypeId=reqCreateRoomDTO.getRoomTypeId();
        List<Amenities> amenities_id=this.amenityRepository.findAllById(reqCreateRoomDTO.getAmenities_id());
        List<View> viewList=this.viewRepository.findAllById(reqCreateRoomDTO.getViewIds());
        Optional<Hotel> optionalHotel = this.hotelRepository.findById(reqCreateRoomDTO.getHotelId());
        //Optional<RoomType> optionalRoomType = this.roomTypeRepository.findById(roomTypeId);
        // discount_id trong body không còn dùng: gán phòng cho discount giờ nằm ở
        // Discount.roomIds (docs/modules/Discount/DISCOUNT_API.md), discount có
        // roomIds = [] tự áp cho cả phòng tạo sau.

        List<String> error= new ArrayList<>();
        if (optionalHotel.isEmpty()) {
            error.add("Hotel not found");
        }
//        if (optionalRoomType.isEmpty()) {
//            error.add("Room type not found");
//        }
        if (!error.isEmpty()) {
            throw new ExceptionMessageArrayList(error);
        }
        Hotel hotel=optionalHotel.get();
        Long user_id= JwtUtils.getIdUserLogin();
        // "user này có thuộc hotel đang tạo phòng không" giờ tra qua
        // User.hotel (1 user chỉ thuộc đúng 1 hotel), không còn Hotel.user.
        User caller = this.userRepository.getReferenceById(user_id);
        if (caller.getHotel() == null || !caller.getHotel().getId().equals(hotel.getId())){
            throw new Forbidden("You are not authorized to create room in this hotel");
        }
        Room room = new Room();

        room.setName(reqCreateRoomDTO.getName());
        room.setPrice(reqCreateRoomDTO.getPrice());
        room.setHotel(hotel);
        //room.setRoomType(optionalRoomType.get());
        room.setRoomType(null);
        room.setCapacity(reqCreateRoomDTO.getCapacity());
        room.setThumbnail(reqCreateRoomDTO.getThumbnail());
        room.setAllowSmoking(reqCreateRoomDTO.getAllowSmoking());
        room.setAllowPets(reqCreateRoomDTO.getAllowPets());
        room.setCancellationPolicy(reqCreateRoomDTO.getCancellationPolicy());
        room.setDescription(reqCreateRoomDTO.getDescription());
        room.setAmenities(amenities_id);
        room.setViews(viewList);
        Room created= this.roomRepository.save(room);
        recalculateAveragePrice(hotel.getId());

        //this.fileService.upload_room_ThumbImg(file,
               // optionalHotel.get().getId(), created.getId());
        return this.roomRepository.save(created);
    }

    // Hotel.averagePrice tự tính lại (KHÔNG cho sửa tay) mỗi khi 1 room được
    // thêm/sửa giá/xoá — gọi ở create_room/update_room/delete_room. Luôn
    // tính lại từ đầu bằng AVG() thay vì cộng/trừ dần, tránh bug trôi số theo
    // thời gian; chi phí 1 query aggregate không đáng kể. null nếu hotel hết
    // room (vd. xoá room cuối cùng) — FE tự ẩn badge giá khi null.
    private void recalculateAveragePrice(Long hotelId) {
        Double avg = this.roomRepository.findAveragePriceByHotelId(hotelId);
        this.hotelRepository.findById(hotelId).ifPresent(hotel -> {
            hotel.setAveragePrice(avg == null ? null : BigDecimal.valueOf(avg));
            this.hotelRepository.save(hotel);
        });
    }

    // Backfill 1 lần (idempotent) cho dữ liệu ĐÃ có TRƯỚC KHI field này tồn
    // tại (500 hotel seed sẵn — averagePrice sẽ NULL hết cho tới khi chạy
    // hàm này) — gọi từ StartupRunner lúc khởi động, giống hệt cách
    // MediaService.syncLegacyThumbnailsFromMediaAssets tự "chữa lành".
    public void recalculateAllHotelAveragePrices() {
        this.hotelRepository.findAll().forEach(hotel -> recalculateAveragePrice(hotel.getId()));
    }
    public ResponseEntity<Resource> get_thumbnail(Long id) throws ExceptMessage {
        Optional<Room> optionalRoom = this.roomRepository.findById(id);
        if (optionalRoom.isEmpty()){
            throw new ExceptMessage("This room is not exist");
        }
        return this.fileService.get_RoomImg_Thumbnail(optionalRoom.get().getHotel().getId(),id);
    }
    public ResRoomDTo fetch_id(Long id) throws ExceptMessage{
        Optional<Room> optionalRoom=this.roomRepository.findById(id);
        if (optionalRoom.isEmpty()){
            throw new ExceptMessage("This room is not exist");
        }
        Room room=optionalRoom.get();

        // Endpoint này công khai (xem SecurityConfig.PUBLIC_GET_ENDPOINTS) nên
        // request có thể không có token. Chỉ tra wishlist khi thực sự có user
        // đăng nhập: getCurrentUserLogin() null-safe, getIdUserLogin() thì không.
        boolean wishlisted=false;
        if (JwtUtils.getCurrentUserLogin().isPresent()){
            Long userId= JwtUtils.getIdUserLogin();
            // đúng 1 query: exists (room_id, user_id) trong bảng wishlists
            wishlisted=this.wishlistRepository.existsByRoomAndUser(id,userId);
        }

        ResRoomDTo dto=new ResRoomDTo();
        dto.setId(room.getId());
        dto.setName(room.getName());
        dto.setPrice(room.getPrice());
        dto.setThumbnail(room.getThumbnail());
        dto.setCapacity(room.getCapacity());
        dto.setAllowSmoking(room.getAllowSmoking());
        dto.setAllowPets(room.getAllowPets());
        dto.setCancellationPolicy(room.getCancellationPolicy());
        dto.setDescription(room.getDescription());
        dto.setCreatedAt(room.getCreatedAt());
        dto.setUpdatedAt(room.getUpdatedAt());
        dto.setCreatedBy(room.getCreatedBy());
        dto.setUpdatedBy(room.getUpdatedBy());
        dto.setRoomType(room.getRoomType());
        dto.setAmenities(room.getAmenities());
        dto.setImages(room.getImages());
        dto.setDiscounts(findDiscountTags(List.of(room.getId())).getOrDefault(room.getId(), new ArrayList<>()));
        dto.setWishlisted(wishlisted);

        // Booking window tính lại mỗi lần fetch: minDate = now + 36h,
        // maxDate = now + 2 tháng. minDate lấy phần ngày sau khi cộng giờ.
        LocalDate minDate = LocalDateTime.now().plusHours(36).toLocalDate();
        LocalDate maxDate = LocalDate.now().plusMonths(2);

        // Đúng 1 query: chỉ các booking của room này có giao với window.
        // Cắt (clamp) từng booking về trong window ngay trong bộ nhớ:
        //   startDate = MAX(checkIn, minDate), endDate = MIN(checkOut, maxDate).
        List<ResUnavailableRange> unavailableRanges = new ArrayList<>();
        for (Booking booking : this.bookingRepository.findOverlappingByRoom(id, minDate, maxDate, LocalDateTime.now())) {
            LocalDate startDate = booking.getCheckIn().isBefore(minDate) ? minDate : booking.getCheckIn();
            LocalDate endDate = booking.getCheckOut().isAfter(maxDate) ? maxDate : booking.getCheckOut();
            unavailableRanges.add(new ResUnavailableRange(startDate, endDate));
        }
        dto.setMinDate(minDate);
        dto.setMaxDate(maxDate);
        dto.setUnavailableRanges(unavailableRanges);
        return dto;
    }

    // Tag khuyến mãi cho khách (docs/modules/Discount/DISCOUNT_API.md mục 4):
    // chỉ discount active, endDate >= hôm nay (giờ VN), áp cho phòng (kể cả
    // discount roomIds = [] của hotel). 1 query cho cả lô phòng. Phòng không có
    // tag thì không có key trong map (caller tự lấy []).
    public Map<Long, List<ResDiscountTagDTO>> findDiscountTags(Collection<Long> roomIds) {
        if (roomIds == null || roomIds.isEmpty()) {
            return new HashMap<>();
        }
        return ResDiscountTagDTO.groupByRoom(
                this.roomRepository.findDiscountTagsByRoomIds(roomIds, DiscountPricing.today()));
    }

    // Đổ tag vào field @Transient Room.discounts cho các API trả thẳng entity
    // Room (chi tiết hotel, danh sách hotel, wishlist).
    public void attachDiscountTags(Collection<Room> rooms) {
        if (rooms == null || rooms.isEmpty()) {
            return;
        }
        List<Long> ids = rooms.stream().map(Room::getId).toList();
        Map<Long, List<ResDiscountTagDTO>> tagsByRoom = findDiscountTags(ids);
        for (Room room : rooms) {
            room.setDiscounts(tagsByRoom.getOrDefault(room.getId(), new ArrayList<>()));
        }
    }

    // GET /api/v1/hotel/{id_hotel}/rooms — công khai, có phân trang.
    // Hotel không tồn tại -> 404. Với mỗi phòng gắn cờ wishlisted (false nếu
    // request không kèm token hợp lệ, giống fetch_id).
    // @Transactional: các query đổ collection ở dưới phải chạy chung 1
    // persistence context với trang phòng thì mới init đúng instance.
    @Transactional
    public ResRoomPaginate get_rooms_from_hotel(Long idHotel, Pageable pageable) {
        // query 1 — chỉ check tồn tại, hotel không có -> 404 (khác list phòng rỗng)
        if (!this.hotelRepository.existsById(idHotel)) {
            throw new NotFound("Hotel not found");
        }

        // query 2 — endpoint công khai nên request có thể không kèm token.
        // getCurrentUserLogin() null-safe, getIdUserLogin() thì không -> cùng guard
        // như fetch_id. Chỉ lấy đúng danh sách roomId trong wishlist của user
        // (1 query, không kéo cả entity Wishlist -> tránh N+1 trên Wishlist.room).
        Set<Long> wishRoomIds = Collections.emptySet();
        if (JwtUtils.getCurrentUserLogin().isPresent()) {
            Long userId = JwtUtils.getIdUserLogin();
            wishRoomIds = new HashSet<>(this.wishlistRepository.findRoomIdsByUserId(userId));
        }

        // query 3 (+ count) — trang phòng của hotel
        int current = pageable.getPageNumber() + 1;
        int pageSize = pageable.getPageSize();
        Page<Room> page = this.roomRepository.findRoomsByHotelId(idHotel, pageable);
        List<Room> rooms = page.getContent();

        // Đổ sẵn roomType/amenities/images + tag khuyến mãi cho cả trang bằng số
        // query cố định (không phụ thuộc số phòng) -> hết N+1 ở bước map bên dưới.
        Map<Long, List<ResDiscountTagDTO>> tagsByRoom = Collections.emptyMap();
        if (!rooms.isEmpty()) {
            List<Long> ids = rooms.stream().map(Room::getId).toList();
            this.roomRepository.fetchAmenitiesAndType(ids);
            this.roomRepository.fetchImages(ids);
            tagsByRoom = findDiscountTags(ids);
        }

        Meta meta = new Meta();
        meta.setCurrent(current);
        meta.setPageSize(pageSize);
        meta.setTotal(page.getTotalElements());
        meta.setTotalPages(page.getTotalPages());

        List<ResRoomDTo> result = new ArrayList<>();
        for (Room room : rooms) {
            ResRoomDTo dto = new ResRoomDTo();
            dto.setId(room.getId());
            dto.setName(room.getName());
            dto.setPrice(room.getPrice());
            dto.setThumbnail(room.getThumbnail());
            dto.setCapacity(room.getCapacity());
            dto.setAllowSmoking(room.getAllowSmoking());
            dto.setAllowPets(room.getAllowPets());
            dto.setCancellationPolicy(room.getCancellationPolicy());
            dto.setDescription(room.getDescription());
            dto.setCreatedAt(room.getCreatedAt());
            dto.setUpdatedAt(room.getUpdatedAt());
            dto.setCreatedBy(room.getCreatedBy());
            dto.setUpdatedBy(room.getUpdatedBy());
            dto.setRoomType(room.getRoomType());
            dto.setAmenities(room.getAmenities());
            dto.setImages(room.getImages());
            dto.setDiscounts(tagsByRoom.getOrDefault(room.getId(), new ArrayList<>()));
            // set rỗng khi khách vãng lai -> contains() = false (khớp fetch_id)
            dto.setWishlisted(wishRoomIds.contains(room.getId()));
            result.add(dto);
        }

        ResRoomPaginate res = new ResRoomPaginate();
        res.setMeta(meta);
        res.setResult(result);
        return res;
    }

    // Xoá phòng kéo theo TOÀN BỘ ảnh của phòng (thumbnail + panorama; file R2 xoá sau khi
    // commit) và tour của phòng (khoá ngoại ON DELETE CASCADE) — cùng transaction, lỗi
    // thì rollback hết.
    // cascade = false (mặc định): nếu panorama của phòng đang được hotspot Ở NGOÀI phòng
    // trỏ tới (thường là hotspot "vào phòng" ở hành lang) thì CHẶN bằng 409 kèm danh sách
    // để người dùng xác nhận. cascade = true: xoá luôn, các hotspot đó biến mất theo.
    @Transactional
    public void delete_room(Long room_id, boolean cascade) throws Exception,Forbidden {
        Optional<Room> optionalRoom=this.roomRepository.findDetail(room_id);
        if (optionalRoom.isPresent()){
            Long roomHotelId=optionalRoom.get().getHotel().getId();
            Long current_user_id= JwtUtils.getIdUserLogin();
            if (!this.authorizeUtil.check_role_all("ROOM_DELETE_ALL")){
                User caller = this.userRepository.getReferenceById(current_user_id);
                if (caller.getHotel() == null || !caller.getHotel().getId().equals(roomHotelId)){
                    throw new Forbidden("You are not authorized to delete this room");
                }
            }
            if (!cascade){
                List<String> blockers = this.mediaService.findOwnerBlockers(MediaOwnerType.ROOM, room_id);
                if (!blockers.isEmpty()){
                    throw new Confict(blockers);
                }
            }
            Room room=optionalRoom.get();
            this.mediaService.deleteAllOfOwner(MediaOwnerType.ROOM, room_id);
            this.roomRepository.deleteById(room_id);
           // this.fileService.delete_room(room.getHotel().getId(),room.getId());
            recalculateAveragePrice(roomHotelId);
        }
        else {
            throw new ExceptMessage("This room is not exist");
        }

    }
//    public Boolean overlap(Discounts discount,List<Discounts> discounts_room) {
//        for (Discounts i:discounts_room){
//            if (discount.getStartDate().isAfter(i.getStartDate())
//                    && discount.getEndDate().isBefore(i.getEndDate())){
//                return true;
//            }
//        }
//            return false;
//    }
    public Room update_room(ReqUpdateRoomDTO reqUpdateRoomDTO) throws ExceptionMessageArrayList,ExceptMessage {
        List<String> error=new ArrayList<>();
        Optional<Room> optionalRoom=this.roomRepository.findDetail(reqUpdateRoomDTO.getRoomId());
//        List<Discounts> discounts=this.discountRepository.findAllById(reqUpdateRoomDTO.getDiscount_id());
//        List<Long> discount_id_DTO=reqUpdateRoomDTO.getDiscount_id();
//        List<Long> discount_id= discounts.stream().map(Discounts::getId).toList();
//        if(!discount_id.containsAll(discount_id_DTO)){
//            throw new ExceptMessage("Some discounts are not found");
//        }

        List<View> viewList_id=this.viewRepository.findAllById(reqUpdateRoomDTO.getViewIds());
        List<Amenities> amenities_id=this.amenityRepository.findAllById(reqUpdateRoomDTO.getAmenities_id());
        if (optionalRoom.isPresent()){
            Long roomHotelId=optionalRoom.get().getHotel().getId();
            Long current_user_id= JwtUtils.getIdUserLogin();
            if (!this.authorizeUtil.check_role_all("ROOM_UPDATE_ALL")){
                User caller = this.userRepository.getReferenceById(current_user_id);
                if (caller.getHotel() == null || !caller.getHotel().getId().equals(roomHotelId)){
                    throw new Forbidden("You are not authorized to update this room");
                }
            }
            Room room=optionalRoom.get();
            List<View> viewList_get=room.getViews();

            viewList_id.forEach(view -> {
                boolean check_exist=room
                        .getViews()
                        .contains(view);
                if (!check_exist){
                    viewList_get.add(view);
                }
            });
            List<Amenities> amenities_get=room.getAmenities(); //querry

        amenities_id.forEach(amenities -> {
            boolean check_exist=room
                    .getAmenities()
                    .contains(amenities);
            if (!check_exist){
                amenities_get.add(amenities);
            }
        });


//        List<Discounts> discounts_get=room.getDiscounts();
//
//        for (Discounts discount:discounts){
//            if (overlap(discount,discounts_get)){
//                error.add("This discount overlap with other discounts");
//            }
//            if (discounts_get.contains(discount) && !overlap(discount,discounts_get)) {
//                error.add("This discount is already exist");
//
//                discounts_get.add(discount);
//            }
//        }
            Long roomId=reqUpdateRoomDTO.getRoomId();
            Long hotelId=room.getHotel().getId();
            if (reqUpdateRoomDTO.getThumbnail()!=null){
                room.setThumbnail(reqUpdateRoomDTO.getThumbnail());
            }
            room.setViews(viewList_get);
            room.setAmenities(amenities_get);
            room.setName(reqUpdateRoomDTO.getName());
            room.setPrice(reqUpdateRoomDTO.getPrice());
            room.setCapacity(reqUpdateRoomDTO.getCapacity());
            room.setAllowSmoking(reqUpdateRoomDTO.getAllowSmoking());
            room.setAllowPets(reqUpdateRoomDTO.getAllowPets());
            room.setCancellationPolicy(reqUpdateRoomDTO.getCancellationPolicy());
            room.setDescription(reqUpdateRoomDTO.getDescription());
            Room saved = this.roomRepository.save(room);
            recalculateAveragePrice(hotelId);
            return saved;
        }
        else {
            throw new ExceptMessage("This room is not exist");
        }

    }
    public  Room delete_relationship_room(ReqDelRoomAmenityDTO reqDelRoomAmenityDTO)throws ExceptMessage{
        Optional<Room> optionalRoom=this.roomRepository.findById(reqDelRoomAmenityDTO.getRoom_id());
        if (optionalRoom.isEmpty()){
            throw new ExceptMessage("This room isn't exits");
        }
        Room room=optionalRoom.get();
        List<Amenities> amenities=this.amenityRepository.findAllById(reqDelRoomAmenityDTO.getAmenities_id());
        List<Amenities> amenities_get=room.getAmenities();
        List<View> views=this.viewRepository.findAllById(reqDelRoomAmenityDTO.getViewIds());
        List<View> views_get=room.getViews();
        views_get.removeAll(views);
        amenities_get.removeAll(amenities);
        room.setAmenities(amenities_get);
        room.setViews(views_get);
        return this.roomRepository.save(room);
    }
    public List<Discounts> show_available_discount(Long roomId) throws ExceptMessage{
        Optional<Room> optionalRoom=this.roomRepository.findById(roomId);
        if (optionalRoom.isEmpty()){
            throw new ExceptMessage("This room is not exist");
        }
        //filter room price- discount>0
        //discount.startDate >current date
        //discount.endDate > start date
        //not same discount id
        //discounts are available in room list cannot be used
        //new discount is not available in room list
        //new discount start date > end date in the discount room list
        //overlap discount

        Room room=optionalRoom.get();
        //List<Discounts> discounts=room.getDiscounts();
        return null;
    }
    public List<Room> show_available_room() throws ExceptMessage{
        Long user_id= JwtUtils.getIdUserLogin();
        User caller = this.userRepository.findById(user_id).orElse(null);
        if (caller == null || caller.getHotel() == null){
            throw new Forbidden("You do not own any hotel");
        }
        List<Room> rooms = this.roomRepository.findAllRoomByUser(user_id);
        attachDiscountTags(rooms);
        return rooms;
    }

    // POST /api/v1/rooms/unavailable-ranges — công khai, không cần token.
    // Đúng 2 query: 1 check tồn tại tất cả roomIds, 1 lấy booking đang hiệu
    // lực (chưa cancel, chưa kết thúc) của các room đó. Không loop theo id.
    public List<ResRoomUnavailableRange> get_unavailable_ranges(ReqUnavailableRangesDTO reqUnavailableRangesDTO) throws NotFound {
        List<Long> roomIds = new ArrayList<>(new HashSet<>(reqUnavailableRangesDTO.getRoomIds()));

        // query 1 — validate tất cả roomIds cùng lúc
        List<Room> foundRooms = this.roomRepository.findAllById(roomIds);
        Set<Long> foundIds = new HashSet<>();
        for (Room room : foundRooms) {
            foundIds.add(room.getId());
        }
        List<String> error = new ArrayList<>();
        for (Long roomId : roomIds) {
            if (!foundIds.contains(roomId)) {
                error.add("Room not found: " + roomId);
            }
        }
        if (!error.isEmpty()) {
            throw new NotFound(error);
        }

        // query 2 — booking đang hiệu lực của tất cả room trong 1 lần gọi.
        // Đi qua BookingRoom (không phải Booking) vì 1 booking giờ có thể
        // gồm nhiều room — roomId đúng phải lấy từ BookingRoom.room, không
        // còn Booking.getRoom() (đã bỏ khi 1 booking hỗ trợ nhiều room).
        LocalDate today = LocalDate.now();
        List<BookingRoom> bookingRooms = this.bookingRoomRepository.findActiveByRoomIdsFromDate(roomIds, today, LocalDateTime.now());

        Map<Long, List<ResUnavailableRange>> rangesByRoom = new HashMap<>();
        for (BookingRoom bookingRoom : bookingRooms) {
            Booking booking = bookingRoom.getBooking();
            Long roomId = bookingRoom.getRoom().getId();
            LocalDate startDate = booking.getCheckIn().isBefore(today) ? today : booking.getCheckIn();
            LocalDate endDate = booking.getCheckOut();
            rangesByRoom.computeIfAbsent(roomId, k -> new ArrayList<>())
                    .add(new ResUnavailableRange(startDate, endDate));
        }

        List<ResRoomUnavailableRange> result = new ArrayList<>();
        for (Long roomId : roomIds) {
            result.add(new ResRoomUnavailableRange(roomId, rangesByRoom.getOrDefault(roomId, Collections.emptyList())));
        }
        return result;
    }
}
