package com.smarttask;

import com.smarttask.auth.*;
import com.smarttask.user.Role;
import com.smarttask.user.User;
import com.smarttask.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires — AuthService (Sprint 1)
 * Couverture : register(), login(), cas d'erreur
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService — Tests unitaires")
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User existingUser;

    @BeforeEach
    void setUp() {
        registerRequest = RegisterRequest.builder()
            .fullName("Test Utilisateur")
            .email("test@example.com")
            .password("MonPasse1")
            .build();

        loginRequest = LoginRequest.builder()
            .email("test@example.com")
            .password("MonPasse1")
            .build();

        existingUser = User.builder()
            .id(1L)
            .fullName("Test Utilisateur")
            .email("test@example.com")
            .passwordHash("$2a$12$hashed")
            .role(Role.USER)
            .build();
    }

    // ── Tests inscription ─────────────────────────────────────

    @Test
    @DisplayName("register() → succès avec email unique")
    void register_success() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$12$hashed");
        when(userRepository.save(any(User.class))).thenReturn(existingUser);
        when(jwtService.generateToken(any())).thenReturn("jwt.token.here");

        AuthResponse response = authService.register(registerRequest);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("jwt.token.here");
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");
        assertThat(response.getTokenType()).isEqualTo("Bearer");

        verify(userRepository).save(any(User.class));
        verify(passwordEncoder).encode("MonPasse1");
    }

    @Test
    @DisplayName("register() → erreur si email déjà pris")
    void register_emailAlreadyTaken() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("test@example.com");

        verify(userRepository, never()).save(any());
    }

    // ── Tests connexion ───────────────────────────────────────

    @Test
    @DisplayName("login() → succès avec credentials valides")
    void login_success() {
        when(userRepository.findByEmail("test@example.com"))
            .thenReturn(Optional.of(existingUser));
        when(jwtService.generateToken(any())).thenReturn("jwt.token.here");

        AuthResponse response = authService.login(loginRequest);

        assertThat(response.getToken()).isEqualTo("jwt.token.here");
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");

        verify(authenticationManager).authenticate(any());
        verify(userRepository).resetFailedAttempts("test@example.com");
    }

    @Test
    @DisplayName("login() → erreur si utilisateur inexistant")
    void login_userNotFound() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(loginRequest))
            .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("login() → erreur si compte verrouillé")
    void login_accountLocked() {
        existingUser.setAccountLocked(true);
        existingUser.setLockTime(java.time.LocalDateTime.now().minusMinutes(5)); // verrouillé il y a 5min

        when(userRepository.findByEmail("test@example.com"))
            .thenReturn(Optional.of(existingUser));

        assertThatThrownBy(() -> authService.login(loginRequest))
            .isInstanceOf(org.springframework.security.authentication.LockedException.class);
    }
}
