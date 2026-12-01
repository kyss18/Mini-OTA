package com.Mini_OTA.rebuild.controller.Wishlist;

import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.Wishlist;
import com.Mini_OTA.rebuild.service.WishlistService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1")
public class WishlistController {
    private final WishlistService wishlistService;
    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }
    @PostMapping("/wishlist/rooms/{roomId}")
    @PreAuthorize("hasAuthority('WISHLIST_CREATE')")
    @ResponseBody
    @ApiMessage("Save rooms")
    public Wishlist save_room(@Valid @PathVariable("roomId") Long roomId) throws NotFound {
        return this.wishlistService.save_room(roomId);
    }
    @GetMapping("/wishlist")
    @PreAuthorize("hasAuthority('WISHLIST_READ')")
    @ResponseBody
    @ApiMessage("View your wishlist")
    public List<Wishlist> view_wishlist() throws InternalError {
        return this.wishlistService.find_wishlist();
    }
    @DeleteMapping("/wishlist/rooms/{roomId}")
    @PreAuthorize("hasAuthority('WISHLIST_DELETE')")
    @ResponseBody
    @ApiMessage("Remove a wishlist")
    public void delete_wishlist(@Valid @PathVariable("roomId") Long roomId){
        this.wishlistService.delete_wishlist(roomId);
    }
}
