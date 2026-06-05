package com.smarttask.config;

import com.smarttask.auth.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configuration Spring Security
 *
 * - Désactive CSRF (API REST stateless)
 * - Configure CORS pour Angular (localhost:4200)
 * - Définit les routes publiques et protégées
 * - Intègre le filtre JWT avant UsernamePasswordAuthenticationFilter
 * - Politique de session : STATELESS (JWT, pas de sessions serveur)
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity  // Active @PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    // ── Chaîne de filtres principale ─────────────────────────

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // 1. Désactiver CSRF (inutile pour API REST)
            .csrf(AbstractHttpConfigurer::disable)

            // 2. Configurer CORS
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // 3. Règles d'autorisation des routes
            .authorizeHttpRequests(auth -> auth
                // Routes publiques (pas de JWT requis)
                .requestMatchers(
                    "/api/auth/**",          // register, login, refresh
                    "/swagger-ui/**",        // documentation Swagger
                    "/swagger-ui.html",
                    "/api-docs/**",
                    "/v3/api-docs/**"
                ).permitAll()
                // Routes admin uniquement
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // Tout le reste nécessite un JWT valide
                .anyRequest().authenticated()
            )

            // 4. Politique STATELESS : pas de sessions HTTP
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // 5. Provider d'authentification (BCrypt + UserDetailsService)
            .authenticationProvider(authenticationProvider())

            // 6. Ajouter le filtre JWT avant le filtre standard Spring Security
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // ── CORS ─────────────────────────────────────────────────

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Origines autorisées (Angular dev + prod)
        configuration.setAllowedOriginPatterns(List.of(
            "http://localhost:4200",   // Angular dev
            "http://localhost:3000",   // alternative
            allowedOrigins             // depuis application.properties
        ));

        // Méthodes HTTP autorisées
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

        // Headers autorisés
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Requested-With"));

        // Exposer le header Authorization dans les réponses
        configuration.setExposedHeaders(List.of("Authorization"));

        // Autoriser les credentials (cookies, authorization headers)
        configuration.setAllowCredentials(true);

        // Cache de la préflight request (1 heure)
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    // ── Beans d'authentification ─────────────────────────────

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * BCryptPasswordEncoder avec strength 12.
     * Plus le strength est élevé, plus le hash est lent et sécurisé.
     * 12 ≈ 250ms sur un serveur standard — bon équilibre sécurité/perf.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
