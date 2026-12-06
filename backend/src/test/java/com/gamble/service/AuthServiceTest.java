package com.gamble.service;

import com.gamble.dto.LoginRequest;
import com.gamble.dto.RegisterRequest;
import com.gamble.model.User;
import com.gamble.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, passwordEncoder);
    }

    @Test
    void registerStoresOnlyEncodedPassword() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test User");
        request.setEmail("test@example.com");
        request.setUsername("testuser");
        request.setPassword("password123");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        String storedPassword = userCaptor.getValue().getPassword();
        assertNotEquals(request.getPassword(), storedPassword);
        assertTrue(passwordEncoder.matches(request.getPassword(), storedPassword));
    }

    @Test
    void loginAcceptsMatchingEncodedPassword() {
        String rawPassword = "password123";
        User user = new User();
        user.setUsername("testuser");
        user.setPassword(passwordEncoder.encode(rawPassword));

        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword(rawPassword);
        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("testuser", "testuser"))
                .thenReturn(Optional.of(user));

        assertEquals(user, authService.login(request));
    }

    @Test
    void loginAcceptsEmailAsIdentifier() {
        String rawPassword = "password123";
        User user = new User();
        user.setEmail("test@example.com");
        user.setPassword(passwordEncoder.encode(rawPassword));

        LoginRequest request = new LoginRequest();
        request.setUsername("TEST@example.com");
        request.setPassword(rawPassword);
        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("TEST@example.com", "TEST@example.com"))
                .thenReturn(Optional.of(user));

        assertEquals(user, authService.login(request));
    }

    @Test
    void loginRejectsNonMatchingPassword() {
        User user = new User();
        user.setUsername("testuser");
        user.setPassword(passwordEncoder.encode("password123"));

        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("wrongpassword");
        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("testuser", "testuser"))
                .thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    }

    @Test
    void loginUpgradesLegacyPlainTextPasswordToBcrypt() {
        User user = new User();
        user.setUsername("legacyuser");
        user.setPassword("legacy-password");

        LoginRequest request = new LoginRequest();
        request.setUsername("legacyuser");
        request.setPassword("legacy-password");
        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("legacyuser", "legacyuser"))
                .thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        assertEquals(user, authService.login(request));
        assertNotEquals("legacy-password", user.getPassword());
        assertTrue(passwordEncoder.matches("legacy-password", user.getPassword()));
        verify(userRepository).save(user);
    }

    @Test
    void registrationRejectsUsernameCaseVariant() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test User");
        request.setEmail("new@example.com");
        request.setUsername("TESTUSER");
        request.setPassword("password123");
        when(userRepository.existsByUsernameIgnoreCase("TESTUSER")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> authService.register(request));
    }
}
