package com.agence.repository;

import com.agence.model.HistoriquePrix;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Historique des prix d'une annonce (courbe d'evolution).
 */
public interface HistoriquePrixRepository extends JpaRepository<HistoriquePrix, Long> {

    List<HistoriquePrix> findByBienIdOrderByDateAsc(Long bienId);
}
