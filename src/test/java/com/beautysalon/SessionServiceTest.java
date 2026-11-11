package com.beautysalon;

import com.beautysalon.service.SessionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.User;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    @Mock SessionRegistry sessionRegistry;

    @Test
    void expiresAllSessionsOfTheGivenUser() {
        User ivanova = new User("ivanova", "hash", List.of());
        SessionInformation first = mock(SessionInformation.class);
        SessionInformation second = mock(SessionInformation.class);
        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(ivanova));
        when(sessionRegistry.getAllSessions(ivanova, false)).thenReturn(List.of(first, second));

        new SessionService(sessionRegistry).expireSessionsOf("ivanova");

        verify(first).expireNow();
        verify(second).expireNow();
    }

    @Test
    void doesNotTouchSessionsOfOtherUsers() {
        User petrova = new User("petrova", "hash", List.of());
        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(petrova));

        new SessionService(sessionRegistry).expireSessionsOf("ivanova");

        verify(sessionRegistry, never()).getAllSessions(any(), anyBoolean());
    }
}