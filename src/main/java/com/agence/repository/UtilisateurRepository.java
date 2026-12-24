package com.agence.repository;

import com.agence.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Acces aux comptes utilisateurs (table {@code utilisateur}).
 */
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Tous les comptes tries par nom (tableau de bord admin). */
    java.util.List<Utilisateur> findAllByOrderByNomAsc();
}
