package com.beautysalon;

import com.beautysalon.controller.UserController;
import com.beautysalon.entity.User;
import com.beautysalon.enums.Role;
import com.beautysalon.repository.UserRepository;
import com.beautysalon.service.AuthService;
import com.beautysalon.service.SessionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock UserRepository userRepository;
    @Mock AuthService authService;
    @Mock SessionService sessionService;

    private UserController controller() {
        return new UserController(userRepository, authService, sessionService);
    }

    private User administrator() {
        User u = new User();
        u.setId(2L);
        u.setLogin("ivanova");
        u.setFullName("Иванова Анна");
        u.setRole(Role.ADMIN);
        u.setActive(true);
        return u;
    }

    @Test
    void disablingUserExpiresTheirSessions() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(administrator()));

        String view = controller().update(2L, "Иванова Анна", Role.ADMIN,
                null, null, null, false, new ExtendedModelMap());

        assertEquals("redirect:/users", view);
        verify(sessionService).expireSessionsOf("ivanova");
    }

    @Test
    void keepingUserActiveDoesNotTouchSessions() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(administrator()));

        controller().update(2L, "Иванова Анна", Role.ADMIN,
                null, null, null, true, new ExtendedModelMap());

        verifyNoInteractions(sessionService);
    }

    @Test
    void invalidDataDoesNotSaveAndDoesNotExpireSessions() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(administrator()));

        String view = controller().update(2L, "", Role.ADMIN,
                null, null, null, false, new ExtendedModelMap());

        assertEquals("user-form", view);
        verify(userRepository, never()).save(ArgumentMatchers.any());
        verifyNoInteractions(sessionService);
    }
}