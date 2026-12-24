package com.agence.repository;

import com.agence.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Acces aux messages de la messagerie interne.
 */
public interface MessageRepository extends JpaRepository<Message, Long> {

    /** Tous les messages ou l'utilisateur est expediteur ou destinataire. */
    List<Message> findByExpediteurIdOrDestinataireIdOrderByDateEnvoiDesc(
            Long expediteurId, Long destinataireId);

    /** Fil de discussion entre deux personnes autour d'une annonce. */
    @Query("""
            SELECT m FROM Message m
            WHERE m.bien.id = :bienId
              AND ((m.expediteur.id = :a AND m.destinataire.id = :b)
                OR (m.expediteur.id = :b AND m.destinataire.id = :a))
            ORDER BY m.dateEnvoi ASC
            """)
    List<Message> findConversation(@Param("bienId") Long bienId,
                                   @Param("a") Long a, @Param("b") Long b);

    /** Messages non lus recus par l'utilisateur (badge du bandeau). */
    long countByDestinataireIdAndLuFalse(Long destinataireId);

    /** Total des messages recus (statistiques du proprietaire). */
    long countByDestinataireId(Long destinataireId);

    /** Marque comme lus les messages recus d'un correspondant au sujet d'une annonce. */
    List<Message> findByDestinataireIdAndExpediteurIdAndBienIdAndLuFalse(
            Long destinataireId, Long expediteurId, Long bienId);
}
