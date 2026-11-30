package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.Wishlist;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.repository.WishlistRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class WishlistService {
    private final WishlistRepository wishlistRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final RoomService roomService;
    public WishlistService(WishlistRepository wishlistRepository, RoomRepository roomRepository, UserRepository userRepository,
                           RoomService roomService) {
        this.wishlistRepository = wishlistRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.roomService = roomService;
    }
    public Wishlist save_room(Long roomId) throws NotFound {
        Optional<Room> roomOptional =this.roomRepository.findById(roomId);
        List<String> error=new ArrayList<>();
        if (roomOptional.isEmpty()){
            error.add("This room is not exist");
        }
        if (error.size()>0){
            throw new NotFound(error);
        }
        Optional<User> optionalUser = this.userRepository.findByEmail(JwtUtils.getCurrentUserLogin().orElse(""));
        Wishlist wishlist=new Wishlist();
        wishlist.setUser(optionalUser.get());
        wishlist.setRoom(roomOptional.get());
        return this.wishlistRepository.save(wishlist);
    }
    public List<Wishlist> find_wishlist(){
        Long userId=JwtUtils.getIdUserLogin();

        if (userId!=null){
            List<Wishlist> wishlists = this.wishlistRepository.findAllByUserId(userId);
            // Tag khuyến mãi trên từng phòng (docs/modules/Discount/DISCOUNT_API.md mục 4).
            List<Room> rooms = new ArrayList<>();
            for (Wishlist wishlist : wishlists) {
                if (wishlist.getRoom() != null) {
                    rooms.add(wishlist.getRoom());
                }
            }
            this.roomService.attachDiscountTags(rooms);
            return wishlists;
        }

        throw new InternalError("User not found");
    }
    public void delete_wishlist(Long roomId) throws NotFound{
        List<String> error=new ArrayList<>();
        Optional<Room> optionalRoom=this.roomRepository.findById(roomId);
        if (optionalRoom.isEmpty()){
            error.add("This room is not exist");
        }
        if (error.size()>0){
            throw new NotFound(error);
        }
        Long userId=JwtUtils.getIdUserLogin();

    Optional<Wishlist> optionalWishlist=this.wishlistRepository.findByRoomIdAndUserId(roomId,userId);
    if (optionalWishlist.isPresent()){

        this.wishlistRepository.deleteById(optionalWishlist.get().getId());
    }
    else {
        error.add("This room is not exist in wishlist");
    }
    if (error.size()>0){
        throw new NotFound(error);
    }
    }
}
