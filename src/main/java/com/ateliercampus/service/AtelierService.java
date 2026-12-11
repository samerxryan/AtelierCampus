package com.ateliercampus.service;

import com.ateliercampus.dto.AtelierDto;
import com.ateliercampus.dto.AtelierRequest;
import com.ateliercampus.entity.Atelier;
import com.ateliercampus.entity.Inscription.Statut;
import com.ateliercampus.exception.ApiException;
import com.ateliercampus.repository.AtelierRepository;
import com.ateliercampus.repository.InscriptionRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Règles métier liées au catalogue et à l'administration des ateliers.
 * Aucune logique HTTP ici : les contrôleurs se contentent de traduire le
 * protocole REST vers ces opérations transactionnelles.
 */
@Service
public class AtelierService {

    private final AtelierRepository ateliers;
    private final InscriptionRepository inscriptions;

    public AtelierService(AtelierRepository ateliers, InscriptionRepository inscriptions) {
        this.ateliers = ateliers;
        this.inscriptions = inscriptions;
    }

    /** Catalogue public : ateliers futurs avec au moins une place disponible. */
    @Transactional(readOnly = true)
    public List<AtelierDto> catalogue(String recherche) {
        return ateliers.findFutureAvailable(LocalDateTime.now(), normaliser(recherche), Statut.CONFIRMEE)
                .stream()
                .map(this::versDto)
                .toList();
    }

    /** Vue complète réservée au tableau de bord gestionnaire. */
    @Transactional(readOnly = true)
    public List<AtelierDto> tous() {
        return ateliers.findAll(Sort.by(Sort.Direction.ASC, "dateHeure"))
                .stream()
                .map(this::versDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AtelierDto detail(Long id) {
        Atelier atelier = ateliers.findById(id)
                .orElseThrow(() -> ApiException.introuvable("Atelier introuvable : " + id));
        return versDto(atelier);
    }

    /** Recherche paramétrée par titre (démonstration JPQL). */
    @Transactional(readOnly = true)
    public List<AtelierDto> rechercherParTitre(String recherche) {
        if (recherche == null || recherche.isBlank()) {
            throw ApiException.requeteInvalide("Le paramètre de recherche est obligatoire");
        }
        return ateliers.searchByTitre(recherche.trim()).stream().map(this::versDto).toList();
    }

    @Transactional
    public AtelierDto creer(AtelierRequest requete) {
        Atelier atelier = new Atelier(
                null,
                requete.titre().trim(),
                requete.description().trim(),
                requete.dateHeure(),
                requete.capacite(),
                nettoyer(requete.animateur()),
                nettoyer(requete.salle()),
                nettoyer(requete.niveau())
        );
        Atelier enregistre = ateliers.save(atelier);
        return AtelierDto.from(enregistre, 0);
    }

    @Transactional
    public AtelierDto modifier(Long id, AtelierRequest requete) {
        Atelier atelier = ateliers.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.introuvable("Atelier introuvable : " + id));
        long confirmees = inscriptions.countByAtelier_IdAndStatut(id, Statut.CONFIRMEE);
        if (requete.capacite() < confirmees) {
            throw ApiException.conflit(
                    "La capacité ne peut pas être inférieure aux " + confirmees + " inscription(s) confirmée(s)");
        }
        atelier.setTitre(requete.titre().trim());
        atelier.setDescription(requete.description().trim());
        atelier.setDateHeure(requete.dateHeure());
        atelier.setCapacite(requete.capacite());
        atelier.setAnimateur(nettoyer(requete.animateur()));
        atelier.setSalle(nettoyer(requete.salle()));
        atelier.setNiveau(nettoyer(requete.niveau()));
        return AtelierDto.from(atelier, confirmees);
    }

    @Transactional
    public void supprimer(Long id) {
        Atelier atelier = ateliers.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.introuvable("Atelier introuvable : " + id));
        long confirmees = inscriptions.countByAtelier_IdAndStatut(id, Statut.CONFIRMEE);
        if (confirmees > 0) {
            throw ApiException.conflit(
                    "Suppression impossible : " + confirmees + " inscription(s) confirmée(s) existent");
        }
        // Les inscriptions annulées n'occupent aucune place et peuvent être purgées.
        inscriptions.deleteByAtelier_IdAndStatut(id, Statut.ANNULEE);
        ateliers.delete(atelier);
    }

    private AtelierDto versDto(Atelier atelier) {
        long confirmees = inscriptions.countByAtelier_IdAndStatut(atelier.getId(), Statut.CONFIRMEE);
        return AtelierDto.from(atelier, confirmees);
    }

    private static String normaliser(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }

    private static String nettoyer(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }
}
