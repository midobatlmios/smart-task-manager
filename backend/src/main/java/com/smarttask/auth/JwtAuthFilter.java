package com.smarttask.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtre JWT — Intercepte chaque requête HTTP et valide le token
 *
 * Flux :
 * 1. Lire le header "Authorization: Bearer <token>"
 * 2. Extraire l'email du token
 * 3. Charger l'utilisateur depuis la base
 * 4. Valider le token (signature + expiry + email)
 * 5. Mettre l'authentification dans le SecurityContext
 *
 * S'exécute UNE SEULE FOIS par requête (OncePerRequestFilter).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // 1. Récupérer le header Authorization
        final String authHeader = request.getHeader("Authorization");

        // Passer si pas de token (routes publiques : /auth/**, /swagger-ui/**)
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2. Extraire le token (après "Bearer ")
        final String jwt = authHeader.substring(7);

        try {
            // 3. Extraire l'email du token
            final String userEmail = jwtService.extractUsername(jwt);

            // 4. Si email présent et pas encore authentifié dans ce contexte
            if (userEmail != null &&
                SecurityContextHolder.getContext().getAuthentication() == null) {

                // 5. Charger les détails de l'utilisateur depuis MySQL
                UserDetails userDetails = userDetailsService.loadUserByUsername(userEmail);

                // 6. Valider le token
                if (jwtService.isTokenValid(jwt, userDetails)) {
                    // 7. Créer l'objet d'authentification Spring Security
                    UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                        );
                    authToken.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request)
                    );

                    // 8. Mettre dans le SecurityContext (thread-local)
                    SecurityContextHolder.getContext().setAuthentication(authToken);

                    log.debug("Utilisateur authentifié via JWT : {}", userEmail);
                }
            }
        } catch (Exception e) {
            log.warn("Erreur de validation JWT : {}", e.getMessage());
            // Ne pas bloquer la requête ici — SecurityConfig renverra 401
        }

        filterChain.doFilter(request, response);
    }
}
