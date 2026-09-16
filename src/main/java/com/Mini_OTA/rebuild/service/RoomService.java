package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.component.HotelStorage;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqDelRoomAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUpdateRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.JwtUtils;
import jakarta.transaction.Transactional;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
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


    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository, FileService fileService, AmenityRepository amenityRepository,
                       RoomTypeRepository roomTypeRepository, ViewRepository viewRepository, DiscountRepository discountRepository, AuthorizeUtil authorizeUtil,
                       UserRepository userRepository) {
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
        this.fileService = fileService;
        this.amenityRepository = amenityRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.viewRepository = viewRepository;
        this.discountRepository = discountRepository;

        this.authorizeUtil = authorizeUtil;
        this.userRepository = userRepository;
    }
//before create room check if hotel exits in this user first

    public Room create_room(ReqCreateRoomDTO reqCreateRoomDTO)throws ExceptionMessageArrayList,Forbidden {
        Long roomTypeId=reqCreateRoomDTO.getRoomTypeId();
        List<Amenities> amenities_id=this.amenityRepository.findAllById(reqCreateRoomDTO.getAmenities_id());
        List<View> viewList=this.viewRepository.findAllById(reqCreateRoomDTO.getViewIds());
        Optional<Hotel> optionalHotel = this.hotelRepository.findById(reqCreateRoomDTO.getHotelId());
        //Optional<RoomType> optionalRoomType = this.roomTypeRepository.findById(roomTypeId);
        List<Discounts> discounts=this.discountRepository.findAllById(reqCreateRoomDTO.getDiscount_id());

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
    public Room fetch_id(Long id) throws ExceptMessage{
        Optional<Room> optionalRoom=this.roomRepository.findById(id);
        if (optionalRoom.isPresent()){
            return optionalRoom.get();
        }
        else {
            throw new ExceptMessage("This room is not exist");
        }
    }
    @Transactional
    public void delete_room(Long room_id) throws Exception,Forbidden {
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
            Room room=optionalRoom.get();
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
       return this.roomRepository.findAllRoomByUser(user_id);

    }
}
