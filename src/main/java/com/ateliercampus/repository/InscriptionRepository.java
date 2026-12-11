package com.ateliercampus.repository;

import com.ateliercampus.model.Inscription;
import com.ateliercampus.model.Inscription.Statut;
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
    List<Inscription> findByAtelier_IdOrderByDateInscription(Long atelierId);
    void deleteByAtelier_IdAndStatut(Long atelierId, Statut statut);

    /** Explicit JPQL lookup of an authenticated student's confirmed bookings, ordered by date. */
    @Query("select i from Inscription i join fetch i.atelier where i.etudiant.id = :studentId " +
           "and i.statut = :status order by i.atelier.dateHeure")
    List<Inscription> findConfirmedForStudent(@Param("studentId") Long studentId, @Param("status") Statut status);

    @Query("select i from Inscription i join fetch i.etudiant join fetch i.atelier where i.id = :id")
    Optional<Inscription> findDetailedById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inscription i where i.id = :id")
    Optional<Inscription> findByIdForUpdate(@Param("id") Long id);
}
