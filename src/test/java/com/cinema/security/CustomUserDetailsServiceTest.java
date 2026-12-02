package com.cinema.security;

import com.cinema.model.CustomerUser;
import com.cinema.model.User;
import com.cinema.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@SpringBootTest(classes = CustomUserDetailsService.class)
class CustomUserDetailsServiceTest {

    @MockitoBean
    private UserRepository users;

    @Autowired
    private CustomUserDetailsService service;

    @Test
    void loadsUserAndConvertsRoleToSpringAuthority() {
        User customer = new CustomerUser("customer", "$2a$10$hash",
                "Иванов", "Иван", "customer@example.com");
        when(users.findById("customer")).thenReturn(Optional.of(customer));

        UserDetails details = service.loadUserByUsername("customer");

        assertEquals("customer", details.getUsername());
        assertEquals("$2a$10$hash", details.getPassword());
        assertEquals("ROLE_CUSTOMER", details.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void rejectsUnknownUser() {
        when(users.findById("missing")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername("missing"));
    }
}
