package com.integralab.gamification;

import com.integralab.users.User;
import com.integralab.users.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BadgeControllerTest {

    @Test
    void badgesFollowTheRequestedLanguage() {
        User user = new User();
        UserDetails principal = mock(UserDetails.class);
        when(principal.getUsername()).thenReturn("student@example.com");
        UserRepository users = mock(UserRepository.class);
        when(users.findByEmail("student@example.com")).thenReturn(Optional.of(user));
        Badge badge = new Badge();
        badge.setName("Primeira Requisição");
        badge.setNameEn("First Request");
        BadgeService badges = mock(BadgeService.class);
        when(badges.getUserBadges(user)).thenReturn(List.of(badge));
        BadgeController controller = new BadgeController(badges, users);

        assertEquals("First Request", controller.getMyBadges(principal, "en").getBody().get(0).getName());
        assertEquals("Primeira Requisição", controller.getMyBadges(principal, "pt-BR").getBody().get(0).getName());
    }
}
