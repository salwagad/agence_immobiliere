package com.agence.repository;

import com.agence.model.RechercheEnregistree;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Recherches enregistrees (alertes e-mail automatiques).
 */
public interface RechercheEnregistreeRepository extends JpaRepository<RechercheEnregistree, Long> {

    List<RechercheEnregistree> findByUtilisateurIdOrderByDateCreationDesc(Long utilisateurId);

    /** Toutes les alertes actives (pour les declencher a chaque publication). */
    List<RechercheEnregistree> findAllByOrderByDateCreationDesc();
}
