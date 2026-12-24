package com.agence.model;

import com.agence.model.enumeration.TypeBien;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Recherche enregistree = ALERTE E-MAIL automatique.
 *
 * <p>L'utilisateur sauvegarde ses criteres (ville, budget, type, distance…)
 * depuis la page de recherche. A chaque publication d'une annonce qui
 * correspond, le site lui envoie un e-mail (« 1 nouvelle annonce
 * correspond a votre alerte »).</p>
 */
@Entity
@Table(name = "recherche_enregistree")
public class RechercheEnregistree {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    /** Nom donne par l'utilisateur (ex. « Appartement a Tunis &lt; 800 DT »). */
    @Column(nullable = false, length = 150)
    private String nom;

    // --- Criteres ---
    private String ville;
    private BigDecimal prixMin;
    private BigDecimal prixMax;

    @Enumerated(EnumType.STRING)
    private TypeBien typeBien;

    private Integer nbPiecesMin;
    private Integer surfaceMin;

    /** Critere geographique : proche d'un point (rayon en km). */
    private Double latitude;
    private Double longitude;
    private Integer rayonKm;

    @Column(nullable = false)
    private LocalDateTime dateCreation = LocalDateTime.now();

    private LocalDateTime derniereAlerte;
    private int nbAlertes = 0;

    public RechercheEnregistree() {
    }

    public Long getId() { return id; }
    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur u) { this.utilisateur = u; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }
    public BigDecimal getPrixMin() { return prixMin; }
    public void setPrixMin(BigDecimal p) { this.prixMin = p; }
    public BigDecimal getPrixMax() { return prixMax; }
    public void setPrixMax(BigDecimal p) { this.prixMax = p; }
    public TypeBien getTypeBien() { return typeBien; }
    public void setTypeBien(TypeBien t) { this.typeBien = t; }
    public Integer getNbPiecesMin() { return nbPiecesMin; }
    public void setNbPiecesMin(Integer n) { this.nbPiecesMin = n; }
    public Integer getSurfaceMin() { return surfaceMin; }
    public void setSurfaceMin(Integer s) { this.surfaceMin = s; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double l) { this.latitude = l; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double l) { this.longitude = l; }
    public Integer getRayonKm() { return rayonKm; }
    public void setRayonKm(Integer r) { this.rayonKm = r; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDerniereAlerte() { return derniereAlerte; }
    public void setDerniereAlerte(LocalDateTime d) { this.derniereAlerte = d; }
    public int getNbAlertes() { return nbAlertes; }
    public void setNbAlertes(int n) { this.nbAlertes = n; }
}
