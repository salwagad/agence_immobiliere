package com.agence.repository;

import com.agence.model.Favori;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Annonces favorites (coups de coeur de l'utilisateur).
 */
public interface FavoriRepository extends JpaRepository<Favori, Long> {

    List<Favori> findByUtilisateurIdOrderByDateAjoutDesc(Long utilisateurId);

    Optional<Favori> findByUtilisateurIdAndBienId(Long utilisateurId, Long bienId);

    boolean existsByUtilisateurIdAndBienId(Long utilisateurId, Long bienId);

    void deleteByUtilisateurIdAndBienId(Long utilisateurId, Long bienId);
}
