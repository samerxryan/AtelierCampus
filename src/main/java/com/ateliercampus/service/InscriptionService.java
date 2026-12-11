package com.ateliercampus.service;

import com.ateliercampus.dto.InscriptionDto;
import com.ateliercampus.entity.Atelier;
import com.ateliercampus.entity.Etudiant;
import com.ateliercampus.entity.Inscription;
import com.ateliercampus.entity.Inscription.Statut;
import com.ateliercampus.exception.ApiException;
import com.ateliercampus.repository.AtelierRepository;
import com.ateliercampus.repository.EtudiantRepository;
import com.ateliercampus.repository.InscriptionRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cœur métier des inscriptions.
 *
 * <p>Les opérations d'écriture sont transactionnelles. La ligne atelier est
 * verrouillée en écriture (SELECT ... FOR UPDATE) avant tout contrôle de
 * capacité ; deux requêtes simultanées sur la dernière place sont donc
 * sérialisées. La contrainte unique (etudiant_id, atelier_id) constitue la
 * seconde ligne de défense au niveau de la base.</p>
 */
@Service
public class InscriptionService {

    private final AtelierRepository ateliers;
    private final EtudiantRepository etudiants;
    private final InscriptionRepository inscriptions;

    public InscriptionService(AtelierRepository ateliers,
                              EtudiantRepository etudiants,
                              InscriptionRepository inscriptions) {
        this.ateliers = ateliers;
        this.etudiants = etudiants;
        this.inscriptions = inscriptions;
    }

    /**
     * Inscrit l'étudiant authentifié à un atelier futur.
     * Une inscription annulée est réactivée (même ligne, même identifiant)
     * au lieu de créer un doublon.
     */
    @Transactional
    public InscriptionDto inscrire(String emailAuthentifie, Long atelierId) {
        Etudiant etudiant = etudiant(emailAuthentifie);

        // Verrou pessimiste : point de sérialisation des demandes concurrentes.
        Atelier atelier = ateliers.findByIdForUpdate(atelierId)
                .orElseThrow(() -> ApiException.introuvable("Atelier introuvable : " + atelierId));

        if (!atelier.getDateHeure().isAfter(LocalDateTime.now())) {
            throw ApiException.conflit("Cet atelier a déjà commencé : les inscriptions sont fermées");
        }

        Inscription existante = inscriptions
                .findByEtudiant_IdAndAtelier_Id(etudiant.getId(), atelier.getId())
                .orElse(null);
        if (existante != null && existante.getStatut() == Statut.CONFIRMEE) {
            throw ApiException.conflit("Vous êtes déjà inscrit à cet atelier");
        }

        long confirmees = inscriptions.countByAtelier_IdAndStatut(atelier.getId(), Statut.CONFIRMEE);
        if (confirmees >= atelier.getCapacite()) {
            throw ApiException.conflit("Cet atelier est complet : aucune place disponible");
        }

        Inscription inscription = existante != null ? existante : new Inscription();
        inscription.setEtudiant(etudiant);
        inscription.setAtelier(atelier);
        inscription.setStatut(Statut.CONFIRMEE);
        inscription.setDateInscription(LocalDateTime.now());
        try {
            Inscription enregistree = inscriptions.saveAndFlush(inscription);
            return InscriptionDto.from(enregistree);
        } catch (DataIntegrityViolationException ex) {
            // Filet de sécurité si deux transactions contournent le verrou.
            throw ApiException.conflit("Une inscription existe déjà pour cet étudiant et cet atelier");
        }
    }

    /**
     * Annule une inscription appartenant à l'étudiant authentifié.
     * Le contrôle de propriété est effectué côté serveur, sur l'email de la
     * session, jamais sur un identifiant fourni par le client.
     */
    @Transactional
    public InscriptionDto annuler(String emailAuthentifie, Long inscriptionId) {
        Inscription inscription = inscriptions.findByIdForUpdate(inscriptionId)
                .orElseThrow(() -> ApiException.introuvable("Inscription introuvable : " + inscriptionId));

        if (!inscription.getEtudiant().getEmail().equalsIgnoreCase(emailAuthentifie)) {
            throw ApiException.interdit("Cette inscription appartient à un autre étudiant");
        }

        Atelier atelier = ateliers.findByIdForUpdate(inscription.getAtelier().getId())
                .orElseThrow(() -> ApiException.introuvable("Atelier introuvable"));

        if (!atelier.getDateHeure().isAfter(LocalDateTime.now())) {
            throw ApiException.conflit("Annulation impossible : l'atelier a déjà commencé");
        }
        if (inscription.getStatut() == Statut.ANNULEE) {
            throw ApiException.conflit("Cette inscription est déjà annulée");
        }

        inscription.setStatut(Statut.ANNULEE);
        Inscription enregistree = inscriptions.saveAndFlush(inscription);
        return InscriptionDto.from(enregistree);
    }

    /**
     * Inscriptions de l'étudiant authentifié. Par défaut, l'historique complet
     * (CONFIRMEE et ANNULEE) est renvoyé afin de permettre l'annulation et la
     * réactivation depuis l'interface. Le paramètre confirmees=true applique
     * la requête JPQL filtrée.
     */
    @Transactional(readOnly = true)
    public List<InscriptionDto> mesInscriptions(String emailAuthentifie, boolean confirmeesSeulement) {
        Etudiant etudiant = etudiant(emailAuthentifie);
        List<Inscription> resultat = confirmeesSeulement
                ? inscriptions.findConfirmedForStudent(etudiant.getId(), Statut.CONFIRMEE)
                : inscriptions.findByEtudiant_IdOrderByDateInscriptionDesc(etudiant.getId());
        return resultat.stream().map(InscriptionDto::from).toList();
    }

    /** Liste des inscriptions d'un atelier, réservée au gestionnaire. */
    @Transactional(readOnly = true)
    public List<InscriptionDto> participants(Long atelierId) {
        if (!ateliers.existsById(atelierId)) {
            throw ApiException.introuvable("Atelier introuvable : " + atelierId);
        }
        return inscriptions.findByAtelier_IdOrderByDateInscriptionAsc(atelierId)
                .stream()
                .map(InscriptionDto::from)
                .toList();
    }

    private Etudiant etudiant(String email) {
        return etudiants.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.introuvable("Compte étudiant introuvable"));
    }
}
