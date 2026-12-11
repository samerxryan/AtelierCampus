package com.ateliercampus.security;

import com.ateliercampus.repository.EtudiantRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

/**
 * Configuration de sécurité de la Partie 3.
 *
 * <ul>
 *   <li>authentification par session, mots de passe BCrypt ;</li>
 *   <li>autorisations par rôle sur chaque route ;</li>
 *   <li>CSRF actif sur toutes les écritures, jeton stocké en session ;</li>
 *   <li>réponses JSON 401/403 pour l'API ;</li>
 *   <li>cookie de session HttpOnly et SameSite=Strict (application.properties).</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public UserDetailsService userDetailsService(EtudiantRepository etudiants) {
        return email -> etudiants.findByEmailIgnoreCase(email)
                .map(etudiant -> User.withUsername(etudiant.getEmail())
                        .password(etudiant.getMotDePasse())
                        .roles(etudiant.getRole().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable"));
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration)
            throws Exception {
        return configuration.getAuthenticationManager();
    }

    /** Repository utilisé explicitement par le contrôleur de connexion. */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           SecurityContextRepository securityContextRepository) throws Exception {
        HttpSessionCsrfTokenRepository csrfRepository = new HttpSessionCsrfTokenRepository();
        csrfRepository.setHeaderName("X-CSRF-TOKEN");

        http
                .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository))
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fixation -> fixation.migrateSession()))
                .authorizeHttpRequests(auth -> auth
                        // Ressources publiques de démonstration
                        .requestMatchers("/", "/index.html", "/app.css", "/app.js",
                                "/verification.html", "/concurrence-evidence.json",
                                "/favicon.ico", "/assets/**").permitAll()
                        .requestMatchers("/api/csrf", "/api/auth/login").permitAll()

                        // Administration des ateliers (GESTIONNAIRE) : règles
                        // spécifiques déclarées AVANT le motif public générique,
                        // sinon "/api/ateliers/*" capterait aussi "/tous".
                        .requestMatchers(HttpMethod.GET, "/api/ateliers/tous").hasRole("GESTIONNAIRE")
                        .requestMatchers(HttpMethod.GET, "/api/ateliers/*/inscriptions").hasRole("GESTIONNAIRE")
                        .requestMatchers(HttpMethod.GET, "/api/ateliers/*/inscrits").hasRole("GESTIONNAIRE")
                        .requestMatchers(HttpMethod.POST, "/api/ateliers").hasRole("GESTIONNAIRE")
                        .requestMatchers(HttpMethod.PUT, "/api/ateliers/*").hasRole("GESTIONNAIRE")
                        .requestMatchers(HttpMethod.DELETE, "/api/ateliers/*").hasRole("GESTIONNAIRE")

                        // Lecture publique du catalogue
                        .requestMatchers(HttpMethod.GET, "/api/ateliers/recherche").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/ateliers").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/ateliers/*").permitAll()

                        // Espace étudiant
                        .requestMatchers("/api/mes-inscriptions").hasRole("ETUDIANT")
                        .requestMatchers("/api/inscriptions/**").hasRole("ETUDIANT")

                        // Profil authentifié
                        .requestMatchers("/api/me").authenticated()
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, ex) ->
                                ecrireJson(response, HttpStatus.UNAUTHORIZED,
                                        "{\"status\":401,\"erreur\":\"Authentification requise\"}"))
                        .accessDeniedHandler((request, response, ex) ->
                                ecrireJson(response, HttpStatus.FORBIDDEN,
                                        "{\"status\":403,\"erreur\":\"Accès interdit\"}")))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value())));

        return http.build();
    }

    private static void ecrireJson(jakarta.servlet.http.HttpServletResponse response,
                                   HttpStatus status, String corps) throws java.io.IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(corps);
    }
}
