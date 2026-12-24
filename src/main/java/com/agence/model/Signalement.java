package com.agence.model;

import com.agence.model.enumeration.MotifSignalement;
import com.agence.model.enumeration.StatutSignalement;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Signalement d'une annonce suspecte (anti-fraude).
 *
 * <p>N'importe quel compte connecte peut signaler une annonce depuis sa
 * fiche ; l'ADMIN traite le signalement :</p>
 * <ul>
 *   <li>RETRAITE : l'annonce est retiree du site (annonce fausse) ;</li>
 *   <li>REJETE : signalement infondé, l'annonce reste en ligne.</li>
 * </ul>
 */
@Entity
@Table(name = "signalement")
public class Signalement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "bien_id", nullable = false)
    private BienImmobilier bien;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "auteur_id", nullable = false)
    private Utilisateur auteur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MotifSignalement motif;

    @Column(length = 500)
    private String commentaire;

    @Column(nullable = false)
    private LocalDateTime dateSignalement = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutSignalement statut = StatutSignalement.OUVERT;

    public Signalement() {
    }

    public Signalement(BienImmobilier bien, Utilisateur auteur,
                       MotifSignalement motif, String commentaire) {
        this.bien = bien;
        this.auteur = auteur;
        this.motif = motif;
        this.commentaire = commentaire;
    }

    public Long getId() { return id; }
    public BienImmobilier getBien() { return bien; }
    public Utilisateur getAuteur() { return auteur; }
    public MotifSignalement getMotif() { return motif; }
    public String getCommentaire() { return commentaire; }
    public LocalDateTime getDateSignalement() { return dateSignalement; }
    public StatutSignalement getStatut() { return statut; }
    public void setStatut(StatutSignalement statut) { this.statut = statut; }
}
