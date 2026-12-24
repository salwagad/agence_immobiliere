package com.agence.repository;

import com.agence.model.Signalement;
import com.agence.model.enumeration.StatutSignalement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Signalements d'annonces suspectes (moderation admin).
 */
public interface SignalementRepository extends JpaRepository<Signalement, Long> {

    List<Signalement> findByStatutOrderByDateSignalementDesc(StatutSignalement statut);

    List<Signalement> findAllByOrderByDateSignalementDesc();

    long countByStatut(StatutSignalement statut);

    long countByBienId(Long bienId);
}
