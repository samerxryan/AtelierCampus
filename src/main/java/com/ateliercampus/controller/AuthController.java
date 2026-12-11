package com.ateliercampus.controller;

import com.ateliercampus.dto.CsrfResponse;
import com.ateliercampus.dto.LoginRequest;
import com.ateliercampus.dto.LoginResponse;
import com.ateliercampus.dto.MeResponse;
import com.ateliercampus.service.AuthentificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentification par session.
 *
 * <p>La connexion est un POST protégé par CSRF. Après validation BCrypt,
 * l'identifiant de session est régénéré (protection contre la fixation de
 * session) puis le contexte de sécurité est persisté dans la nouvelle session.</p>
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthentificationService authentificationService;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(AuthentificationService authentificationService,
                          SecurityContextRepository securityContextRepository) {
        this.authentificationService = authentificationService;
        this.securityContextRepository = securityContextRepository;
    }

    /** Fournit le jeton CSRF de la session courante au frontend. */
    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getToken(), token.getHeaderName());
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest requete,
                               HttpServletRequest request,
                               HttpServletResponse response) {
        Authentication authentication = authentificationService.authentifier(requete);

        // Régénération de l'identifiant de session après authentification.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }

        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(authentication);
        SecurityContextHolder.setContext(contexte);
        securityContextRepository.saveContext(contexte, request, response);

        String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("ROLE_ETUDIANT");
        MeResponse profil = authentificationService.profil(authentication);
        return new LoginResponse(profil.email(), profil.nom(), role.replace("ROLE_", ""));
    }

    @GetMapping("/me")
    public MeResponse me(Authentication authentication) {
        return authentificationService.profil(authentication);
    }
}
