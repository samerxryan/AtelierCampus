package com.ateliercampus.repository;

import com.ateliercampus.entity.Inscription;
import com.ateliercampus.entity.Inscription.Statut;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InscriptionRepository extends JpaRepository<Inscription, Long> {

    long countByAtelier_IdAndStatut(Long atelierId, Statut statut);

    Optional<Inscription> findByEtudiant_IdAndAtelier_Id(Long etudiantId, Long atelierId);

    List<Inscription> findByAtelier_IdOrderByDateInscriptionAsc(Long atelierId);

    List<Inscription> findByEtudiant_IdOrderByDateInscriptionDesc(Long etudiantId);

    void deleteByAtelier_IdAndStatut(Long atelierId, Statut statut);

    /**
     * Requête JPQL paramétrée : inscriptions CONFIRMEE d'un étudiant donné.
     * Le join fetch charge l'atelier afin d'éviter le problème N+1 lors du
     * mapping vers les DTO.
     */
    @Query("""
            select i from Inscription i
            join fetch i.atelier
            where i.etudiant.id = :etudiantId and i.statut = :statut
            order by i.atelier.dateHeure asc
            """)
    List<Inscription> findConfirmedForStudent(@Param("etudiantId") Long etudiantId,
                                              @Param("statut") Statut statut);

    @Query("""
            select i from Inscription i
            join fetch i.etudiant
            join fetch i.atelier
            where i.id = :id
            """)
    Optional<Inscription> findDetailedById(@Param("id") Long id);

    /**
     * Verrou pessimiste sur l'inscription : deux annulations simultanées de la
     * même ligne sont sérialisées avant le contrôle de propriété et de statut.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inscription i where i.id = :id")
    Optional<Inscription> findByIdForUpdate(@Param("id") Long id);
}
