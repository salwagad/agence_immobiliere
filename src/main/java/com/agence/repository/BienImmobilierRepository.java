package com.agence.repository;

import com.agence.model.BienImmobilier;
import com.agence.model.enumeration.StatutBien;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * Acces aux annonces immobilières.
 *
 * <p>Le moteur de recherche (F3.1 a F3.4) est implemente en JPQL :
 * localisation, fourchette de budget et filtres optionnels, sur les
 * SEULES annonces DISPONIBLES — une annonce LOUE, VENDU ou ARCHIVE
 * quitte definitivement les resultats.</p>
 */
public interface BienImmobilierRepository extends JpaRepository<BienImmobilier, Long> {

    /**
     * Recherche d'annonces : localisation + budget + filtres (F3.1 a F3.3).
     * Tous les parametres sont optionnels (null = critere non filtre).
     */
    @Query("""
            SELECT b FROM BienImmobilier b
            WHERE b.statut = com.agence.model.enumeration.StatutBien.DISPONIBLE
              AND (:ville IS NULL OR LOWER(b.adresse.ville) LIKE LOWER(CONCAT('%', :ville, '%')))
              AND (:prixMin IS NULL OR b.prix >= :prixMin)
              AND (:prixMax IS NULL OR b.prix <= :prixMax)
              AND (:typeBien IS NULL OR b.typeBien = :typeBien)
              AND (:nbPiecesMin IS NULL OR b.nbPieces >= :nbPiecesMin)
            ORDER BY b.prix ASC
            """)
    List<BienImmobilier> rechercher(@Param("ville") String ville,
                                    @Param("prixMin") BigDecimal prixMin,
                                    @Param("prixMax") BigDecimal prixMax,
                                    @Param("typeBien") com.agence.model.enumeration.TypeBien typeBien,
                                    @Param("nbPiecesMin") Integer nbPiecesMin);

    /** Annonces publiees par un proprietaire (espace personnel). */
    List<BienImmobilier> findByProprietaireIdOrderByDateCreationDesc(Long proprietaireId);

    /** Annonces DISPONIBLES publiees depuis plus de 30 jours (modération admin). */
    List<BienImmobilier> findByStatutAndDateCreationBefore(
            StatutBien statut, java.time.LocalDateTime limite);

    /** Compteur du tableau de bord. */
    long countByStatut(StatutBien statut);

    /** Toutes les annonces, du plus recent au plus ancien (moderation). */
    List<BienImmobilier> findAllByOrderByDateCreationDesc();
}
