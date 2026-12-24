package com.agence.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Annonce favorite (⭐ « Coups de cœur » de l'utilisateur).
 */
@Entity
@Table(name = "favori",
       uniqueConstraints = @UniqueConstraint(columnNames = {"utilisateur_id", "bien_id"}))
public class Favori {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "bien_id", nullable = false)
    private BienImmobilier bien;

    @Column(nullable = false)
    private LocalDateTime dateAjout = LocalDateTime.now();

    public Favori() {
    }

    public Favori(Utilisateur utilisateur, BienImmobilier bien) {
        this.utilisateur = utilisateur;
        this.bien = bien;
    }

    public Long getId() { return id; }
    public Utilisateur getUtilisateur() { return utilisateur; }
    public BienImmobilier getBien() { return bien; }
    public LocalDateTime getDateAjout() { return dateAjout; }
}
