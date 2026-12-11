package com.ateliercampus.repository;

import com.ateliercampus.model.Atelier;
import com.ateliercampus.model.Inscription.Statut;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AtelierRepository extends JpaRepository<Atelier, Long> {
    /** The correlated count excludes cancelled rows, so cancelled seats are available again. */
    @Query("select a from Atelier a where a.dateHeure > :now " +
           "and (select count(i) from Inscription i where i.atelier = a and i.statut = :status) < a.capacite " +
           "and (:q is null or lower(a.titre) like lower(concat('%', :q, '%'))) order by a.dateHeure")
    List<Atelier> findFutureAvailable(@Param("now") LocalDateTime now, @Param("q") String q,
                                      @Param("status") Statut status);

    /** Pessimistic row lock serializes bookings, capacity changes, cancellations, and deletes for one workshop. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Atelier a where a.id = :id")
    Optional<Atelier> findByIdForUpdate(@Param("id") Long id);
}
