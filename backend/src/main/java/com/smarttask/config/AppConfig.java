package com.smarttask.config;

import com.smarttask.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.client.RestTemplate;

/**
 * Configuration générale de l'application
 * Beans partagés : UserDetailsService, RestTemplate (pour l'API Claude)
 */
@Configuration
@RequiredArgsConstructor
public class AppConfig {

    private final UserRepository userRepository;

    /**
     * UserDetailsService — chargé par Spring Security pour authentifier les utilisateurs
     * Cherche l'utilisateur par email dans MySQL
     */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> userRepository
            .findByEmail(username)
            .orElseThrow(() -> new UsernameNotFoundException(
                "Utilisateur non trouvé : " + username
            ));
    }

    /**
     * RestTemplate — utilisé par AiService pour appeler l'API Anthropic Claude
     * Sprint 3 : sera configuré avec timeout et error handler
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
