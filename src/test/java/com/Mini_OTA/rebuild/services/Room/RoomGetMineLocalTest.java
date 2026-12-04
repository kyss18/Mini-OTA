package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTO;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// GET /api/v1/rooms/me
@ExtendWith(MockitoExtension.class)
public class RoomGetMineLocalTest {
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private RoomService roomService;

    private MockedStatic<JwtUtils> jwtMock;

    @BeforeEach
    void login() {
        jwtMock = Mockito.mockStatic(JwtUtils.class);
        jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
    }

    @AfterEach
    void logout() {
        jwtMock.close();
    }

    @Test
    void user_linked_to_hotel_gets_its_rooms() throws Exception {
        User user = new User();
        user.setHotel(new Hotel());
        RoomType type = new RoomType();
        type.setId(5L);
        type.setName("Deluxe");
        Room room = new Room();
        room.setId(10L);
        room.setRoomNumber("101");
        room.setRoomType(type);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(roomRepository.findAllRoomByUser(1L)).thenReturn(List.of(room));

        List<ResRoomDTO> rooms = roomService.show_available_room();
        assertEquals(1, rooms.size());
        assertEquals(10L, rooms.get(0).getId());
        assertEquals("101", rooms.get(0).getRoomNumber());
        assertEquals(5L, rooms.get(0).getRoomType().getId());
        assertEquals("Deluxe", rooms.get(0).getRoomType().getName());
    }

    @Test
    void user_without_hotel_is_forbidden() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(new User()));

        assertThrows(Forbidden.class, () -> roomService.show_available_room());
        verify(roomRepository, never()).findAllRoomByUser(any());
    }

    @Test
    void unknown_user_is_forbidden() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(Forbidden.class, () -> roomService.show_available_room());
        verify(roomRepository, never()).findAllRoomByUser(any());
    }
}
