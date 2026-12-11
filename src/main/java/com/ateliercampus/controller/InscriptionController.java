package com.ateliercampus.controller;

import com.ateliercampus.dto.InscriptionDto;
import com.ateliercampus.dto.InscriptionRequest;
import com.ateliercampus.service.InscriptionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints d'inscription de l'étudiant authentifié.
 * L'identifiant étudiant n'est jamais lu dans le corps de la requête.
 */
@RestController
@RequestMapping("/api")
public class InscriptionController {

    private final InscriptionService inscriptionService;

    public InscriptionController(InscriptionService inscriptionService) {
        this.inscriptionService = inscriptionService;
    }

    @PostMapping("/inscriptions")
    @ResponseStatus(HttpStatus.CREATED)
    public InscriptionDto inscrire(Authentication authentication,
                                   @Valid @RequestBody InscriptionRequest requete) {
        return inscriptionService.inscrire(authentication.getName(), requete.atelierId());
    }

    @PutMapping("/inscriptions/{id}/annulation")
    public InscriptionDto annuler(Authentication authentication, @PathVariable Long id) {
        return inscriptionService.annuler(authentication.getName(), id);
    }

    /**
     * Inscriptions de l'étudiant connecté. Par défaut l'historique complet
     * (CONFIRMEE + ANNULEE) est renvoyé ; confirmees=true applique le filtre
     * JPQL sur le statut.
     */
    @GetMapping("/mes-inscriptions")
    public List<InscriptionDto> mesInscriptions(Authentication authentication,
                                                @RequestParam(defaultValue = "false") boolean confirmees) {
        return inscriptionService.mesInscriptions(authentication.getName(), confirmees);
    }
}
