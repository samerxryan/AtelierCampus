package com.ateliercampus.service;

import com.ateliercampus.dto.LoginRequest;
import com.ateliercampus.dto.MeResponse;
import com.ateliercampus.entity.Etudiant;
import com.ateliercampus.exception.ApiException;
import com.ateliercampus.repository.EtudiantRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentification déléguée au AuthenticationManager de Spring Security.
 * Les mots de passe sont comparés par le PasswordEncoder BCrypt configuré
 * dans SecurityConfig.
 */
@Service
public class AuthentificationService {

    private final AuthenticationManager authenticationManager;
    private final EtudiantRepository etudiants;

    public AuthentificationService(AuthenticationManager authenticationManager,
                                   EtudiantRepository etudiants) {
        this.authenticationManager = authenticationManager;
        this.etudiants = etudiants;
    }

    public Authentication authentifier(LoginRequest requete) {
        return authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(requete.email(), requete.motDePasse()));
    }

    @Transactional(readOnly = true)
    public MeResponse profil(Authentication authentication) {
        Etudiant etudiant = etudiants.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> ApiException.introuvable("Compte introuvable"));
        return new MeResponse(etudiant.getEmail(), etudiant.getNom(), etudiant.getRole().name());
    }
}
