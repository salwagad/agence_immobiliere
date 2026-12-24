package com.agence.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Evolution du prix d'une annonce (courbe d'historique + badge
 * « prix en baisse »).
 *
 * <p>Une entre est enregistree a la publication et a chaque modification
 * de prix : la fiche affiche la courbe et le badge « 💸 Prix en baisse »
 * quand le prix actuel est inferieur au plus haut prix historique.</p>
 */
@Entity
@Table(name = "historique_prix")
public class HistoriquePrix {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "bien_id", nullable = false)
    private BienImmobilier bien;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal prix;

    @Column(nullable = false)
    private LocalDateTime date = LocalDateTime.now();

    public HistoriquePrix() {
    }

    public HistoriquePrix(BienImmobilier bien, BigDecimal prix) {
        this.bien = bien;
        this.prix = prix;
    }

    public Long getId() { return id; }
    public BienImmobilier getBien() { return bien; }
    public BigDecimal getPrix() { return prix; }
    public LocalDateTime getDate() { return date; }
}
