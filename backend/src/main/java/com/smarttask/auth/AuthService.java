package com.smarttask.auth;

import com.smarttask.user.Role;
import com.smarttask.user.User;
import com.smarttask.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Service d'authentification
 *
 * register() : valide l'email, hashe le mdp, crée le User, retourne JWT
 * login()     : vérifie les credentials, gère les tentatives, retourne JWT
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    // Verrouillage après 5 tentatives échouées
    private static final int MAX_FAILED_ATTEMPTS = 5;
    // Durée du verrouillage : 30 minutes
    private static final int LOCK_DURATION_MINUTES = 30;

    // ── Inscription ───────────────────────────────────────────

    /**
     * Inscrit un nouvel utilisateur et retourne un JWT.
     *
     * @throws IllegalArgumentException si l'email est déjà pris
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // 1. Vérifier que l'email est disponible
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException(
                "Un compte existe déjà avec l'email : " + request.getEmail()
            );
        }

        // 2. Créer l'utilisateur avec mot de passe hashé
        User user = User.builder()
            .fullName(request.getFullName())
            .email(request.getEmail().toLowerCase().trim())
            .passwordHash(passwordEncoder.encode(request.getPassword()))
            .role(Role.USER)
            .build();

        user = userRepository.save(user);
        log.info("Nouvel utilisateur inscrit : {}", user.getEmail());

        // 3. Générer le JWT
        String token = jwtService.generateToken(user);

        return buildAuthResponse(user, token);
    }

    // ── Connexion ─────────────────────────────────────────────

    /**
     * Connecte un utilisateur existant et retourne un JWT.
     *
     * @throws LockedException si le compte est verrouillé
     * @throws BadCredentialsException si les credentials sont invalides
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().toLowerCase().trim();

        // 1. Vérifier si le compte existe et n'est pas verrouillé
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new BadCredentialsException("Email ou mot de passe incorrect"));

        // 2. Vérifier le verrouillage (expiry automatique après 30 min)
        if (user.isAccountLocked()) {
            if (user.getLockTime() != null &&
                user.getLockTime().plusMinutes(LOCK_DURATION_MINUTES).isAfter(LocalDateTime.now())) {
                throw new LockedException(
                    "Compte verrouillé. Réessayez dans " + LOCK_DURATION_MINUTES + " minutes."
                );
            } else {
                // Déverrouiller automatiquement après expiry
                userRepository.resetFailedAttempts(email);
            }
        }

        // 3. Authentifier avec Spring Security (vérifie BCrypt)
        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.getPassword())
            );
        } catch (BadCredentialsException e) {
            // Incrémenter les tentatives échouées
            handleFailedLogin(user);
            throw new BadCredentialsException("Email ou mot de passe incorrect");
        }

        // 4. Réinitialiser les tentatives après succès
        userRepository.resetFailedAttempts(email);

        // 5. Générer le JWT
        String token = jwtService.generateToken(user);
        log.info("Connexion réussie : {}", email);

        return buildAuthResponse(user, token);
    }

    // ── Helpers privés ────────────────────────────────────────

    private void handleFailedLogin(User user) {
        int newFailedAttempts = user.getFailedAttempts() + 1;
        userRepository.incrementFailedAttempts(user.getEmail());

        if (newFailedAttempts >= MAX_FAILED_ATTEMPTS) {
            // Verrouiller le compte
            user.setAccountLocked(true);
            user.setLockTime(LocalDateTime.now());
            userRepository.save(user);
            log.warn("Compte verrouillé après {} tentatives : {}", MAX_FAILED_ATTEMPTS, user.getEmail());
        }
    }

    private AuthResponse buildAuthResponse(User user, String token) {
        return AuthResponse.builder()
            .token(token)
            .tokenType("Bearer")
            .expiresIn(86400) // 24h en secondes
            .user(AuthResponse.UserInfo.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .build())
            .build();
    }
}
