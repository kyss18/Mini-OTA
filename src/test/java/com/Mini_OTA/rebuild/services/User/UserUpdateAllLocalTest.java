package com.Mini_OTA.rebuild.services.User;

import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateAllLocalDTO;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

@ExtendWith(MockitoExtension.class)
public class UserUpdateAllLocalTest {
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private UserService userService;
    @Test
    void update_all_local() {
        Role myRole = new Role();
        myRole.setLevel(5);

        User me = new User();
        me.setId(1L);
        me.setRoles(Set.of(myRole));

        Role userRole = new Role();
        userRole.setLevel(9);

        User userUpdate = new User();
        userUpdate.setId(2L);
        userUpdate.setRoles(Set.of(userRole));

        ReqUpdateAllLocalDTO reqUpdateAllLocalDTO = ReqUpdateAllLocalDTO.builder()
                .id(2L)

                .build();
        User user = new User();
        user.setId(1L);
        try (MockedStatic<JwtUtils> jwtMock =

                     Mockito.mockStatic(JwtUtils.class)) {

            // JwtUtils giả vờ current user id = 1

            jwtMock.when(JwtUtils::getIdUserLogin)
                    .thenReturn(1L);
            //id user and id_update_user are same
        //assertThrows(Forbidden.class,()-> userService.update_All(reqUpdateAllLocalDTO));
            //id_update_user not found
            assertThrows(NotFound.class,()-> userService.update_All(reqUpdateAllLocalDTO));
            //id_update_user available
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(me));
            when(userRepository.updateUserALL(userUpdate.getId())).thenReturn(Optional.of(userUpdate));
            User user1 =this.userService.update_All(reqUpdateAllLocalDTO);
           //Forbidden exception= assertThrows(Forbidden.class,()-> userService.update_All(reqUpdateAllLocalDTO));
//            //assertEquals("You cannot update user with higher role",exception.getMessage());

        }
    }
}
