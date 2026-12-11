package com.ateliercampus.repository;

import com.ateliercampus.entity.Atelier;
import com.ateliercampus.entity.Inscription.Statut;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AtelierRepository extends JpaRepository<Atelier, Long> {

    /**
     * Requête JPQL paramétrée du catalogue.
     *
     * <p>Elle ne retourne que les ateliers futurs dont le nombre d'inscriptions
     * CONFIRMEE est strictement inférieur à la capacité. Les inscriptions
     * ANNULEE sont donc exclues du décompte et libèrent leur place.</p>
     *
     * @param maintenant date/heure de référence (injectée par le service)
     * @param motCle     filtre facultatif sur le titre (null = pas de filtre)
     * @param statut     statut à compter, toujours CONFIRMEE en pratique
     */
    @Query("""
            select a from Atelier a
            where a.dateHeure > :maintenant
              and (select count(i) from Inscription i
                   where i.atelier = a and i.statut = :statut) < a.capacite
              and (:motCle is null or lower(a.titre) like lower(concat('%', :motCle, '%')))
            order by a.dateHeure asc
            """)
    List<Atelier> findFutureAvailable(@Param("maintenant") LocalDateTime maintenant,
                                      @Param("motCle") String motCle,
                                      @Param("statut") Statut statut);

    /**
     * Recherche paramétrée par titre, utilisée pour démontrer le filtrage JPQL
     * et vérifiée par un test sur les données d'initialisation.
     */
    @Query("""
            select a from Atelier a
            where lower(a.titre) like lower(concat('%', :motCle, '%'))
            order by a.dateHeure asc
            """)
    List<Atelier> searchByTitre(@Param("motCle") String motCle);

    /**
     * Verrou pessimiste en écriture sur la ligne atelier. Toutes les opérations
     * qui consomment ou rendent une place (inscription, annulation, réduction
     * de capacité, suppression) passent par ce verrou afin de sérialiser les
     * accès concurrents sur le même atelier.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Atelier a where a.id = :id")
    Optional<Atelier> findByIdForUpdate(@Param("id") Long id);
}
