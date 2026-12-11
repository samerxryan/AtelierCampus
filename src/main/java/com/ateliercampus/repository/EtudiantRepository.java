package com.ateliercampus.repository;

import com.ateliercampus.model.Etudiant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {
    Optional<Etudiant> findByEmailIgnoreCase(String email);
}
