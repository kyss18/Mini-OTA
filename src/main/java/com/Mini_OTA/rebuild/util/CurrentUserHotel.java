package com.Mini_OTA.rebuild.util;

import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.UserRepository;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserHotel {
    private static final long SYSTEM_HOTEL_ID = 0L;

    private final UserRepository userRepository;

    public CurrentUserHotel(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Long currentUserHotelId() {
        User caller = this.userRepository.findById(JwtUtils.getIdUserLogin())
                .orElseThrow(() -> new Forbidden("You do not manage any hotel"));
        if (caller.getHotel() == null || caller.getHotel().getId() == null
                || caller.getHotel().getId() == SYSTEM_HOTEL_ID) {
            throw new Forbidden("You do not manage any hotel");
        }
        return caller.getHotel().getId();
    }
}
