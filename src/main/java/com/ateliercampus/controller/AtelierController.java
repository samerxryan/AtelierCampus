package com.ateliercampus.controller;

import com.ateliercampus.dto.AtelierDto;
import com.ateliercampus.dto.AtelierRequest;
import com.ateliercampus.dto.InscriptionDto;
import com.ateliercampus.service.AtelierService;
import com.ateliercampus.service.InscriptionService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;

/**
 * Contrat REST des ateliers. Les règles métier sont déléguées aux services ;
 * ce contrôleur ne fait que traduire HTTP <-> DTO.
 */
@RestController
@RequestMapping("/api/ateliers")
public class AtelierController {

    private final AtelierService atelierService;
    private final InscriptionService inscriptionService;

    public AtelierController(AtelierService atelierService, InscriptionService inscriptionService) {
        this.atelierService = atelierService;
        this.inscriptionService = inscriptionService;
    }

    /** Catalogue public, avec recherche facultative par titre. */
    @GetMapping
    public List<AtelierDto> catalogue(@RequestParam(required = false) String q) {
        return atelierService.catalogue(q);
    }

    /** Vue complète (passés, complets) réservée au tableau de bord gestionnaire. */
    @GetMapping("/tous")
    public List<AtelierDto> tous() {
        return atelierService.tous();
    }

    /** Recherche JPQL paramétrée par titre. */
    @GetMapping("/recherche")
    public List<AtelierDto> rechercher(@RequestParam String q) {
        return atelierService.rechercherParTitre(q);
    }

    @GetMapping("/{id}")
    public AtelierDto detail(@PathVariable Long id) {
        return atelierService.detail(id);
    }

    @PostMapping
    public ResponseEntity<AtelierDto> creer(@Valid @RequestBody AtelierRequest requete) {
        AtelierDto cree = atelierService.creer(requete);
        return ResponseEntity.created(URI.create("/api/ateliers/" + cree.id())).body(cree);
    }

    @PutMapping("/{id}")
    public AtelierDto modifier(@PathVariable Long id, @Valid @RequestBody AtelierRequest requete) {
        return atelierService.modifier(id, requete);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        atelierService.supprimer(id);
    }

    /** Participants d'un atelier (gestionnaire). */
    @GetMapping("/{id}/inscriptions")
    public List<InscriptionDto> participants(@PathVariable Long id) {
        return inscriptionService.participants(id);
    }

    /** Alias conservé pour la compatibilité avec la première version de l'API. */
    @GetMapping("/{id}/inscrits")
    public List<InscriptionDto> participantsAlias(@PathVariable Long id) {
        return inscriptionService.participants(id);
    }
}
