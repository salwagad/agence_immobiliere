package com.agence.model;

import com.agence.model.enumeration.StatutBien;
import com.agence.model.enumeration.TypeBien;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Annonce immobiliere publiee par un PROPRIETAIRE (table {@code bien_immobilier}).
 *
 * <p>LOGIQUE SANS INTERMEDIAIRE :</p>
 * <ul>
 *   <li>le proprietaire est le COMPTE UTILISATEUR qui a publie — c'est
 *       lui qui gere son annonce (modification, statut, retrait) ;</li>
 *   <li>telephone + WhatsApp : le visiteur contacte le vendeur
 *       DIRECTEMENT depuis la fiche (pas d'intermediaire) ;</li>
 *   <li>statut DISPONIBLE = visible dans la recherche ; LOUE / VENDU /
 *       ARCHIVE = l'annonce quitte la recherche (affaire conclue ou
 *       annonce retiree).</li>
 * </ul>
 *
 * <p>VALIDATIONS :</p>
 * <ul>
 *   <li>prix strictement positif ; surface strictement positive ;</li>
 *   <li>titre, telephone et proprietaire obligatoires.</li>
 * </ul>
 */
@Entity
@Table(name = "bien_immobilier")
public class BienImmobilier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le titre est obligatoire")
    @Column(nullable = false)
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** Prix strictement positif (la base porte aussi un CHECK). */
    @NotNull(message = "Le prix est obligatoire")
    @DecimalMin(value = "0.01", message = "Le prix doit etre strictement positif")
    @Column(precision = 12, scale = 2, nullable = false)
    private BigDecimal prix;

    @NotNull(message = "La surface est obligatoire")
    @Positive(message = "La surface doit etre strictement positive")
    @Column(nullable = false)
    private Double surface;

    @Min(value = 0, message = "Le nombre de pieces ne peut pas etre negatif")
    private int nbPieces;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(nullable = false)
    private TypeBien typeBien;

    /**
     * DISPONIBLE = en ligne dans la recherche ; LOUE / VENDU = affaire
     * conclue (l'annonce disparait) ; ARCHIVE = retiree.
     */
    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(nullable = false)
    private StatutBien statut = StatutBien.DISPONIBLE;

    /** Adresse embarquee (composition 1..1). */
    @Embedded
    private Adresse adresse = new Adresse();

    /**
     * LOCALISATION EXACTE : coordonnees GPS du bien, posees par le
     * proprietaire sur la carte (clic) au moment de la publication.
     * Permet la carte d'affichage et la recherche « le plus proche ».
     */
    private Double latitude;
    private Double longitude;

    /** Photos de l'annonce : chemins relatifs sous /uploads/ (1 a 8). */
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn(name = "ordre")
    @CollectionTable(name = "bien_photo", joinColumns = @JoinColumn(name = "bien_id"))
    private java.util.List<String> photos = new java.util.ArrayList<>();

    /** Equipements / atouts (ascenseur, parking, climatisation...). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "bien_equipement", joinColumns = @JoinColumn(name = "bien_id"))
    private java.util.Set<String> equipements = new java.util.LinkedHashSet<>();

    /** Caracteristiques precises de l'annonce avancee. */
    private Integer nbSallesBain;
    private Integer etage;
    private Integer anneeConstruction;

    /** Compteur de vues (statistiques de l'espace proprietaire). */
    @Column(nullable = false)
    private int vues = 0;

    /**
     * Distance au point cherche — calculee par le moteur de recherche
     * avance (transitoire : jamais en base).
     */
    @Transient
    private Double noteDistance;

    /** Coup de coeur du proprietaire (badge vedette). */
    @Column(nullable = false)
    private boolean coupDeCoeur = false;

    /** Annonce verifiee par l'administrateur (anti-fraude). */
    @Column(nullable = false)
    private boolean verifiee = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dateCreation = LocalDateTime.now();

    /** CONTACT DIRECT — numero affiche sur la fiche. */
    @NotBlank(message = "Le telephone est obligatoire")
    @Column(nullable = false)
    private String telephone;

    /** Numero WhatsApp optionnel (lien wa.me). */
    private String whatsapp;

    /** Le compte proprietaire qui a publie cette annonce. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @NotNull(message = "Le proprietaire est obligatoire")
    @JoinColumn(name = "proprietaire_id", nullable = false)
    private Utilisateur proprietaire;

    public BienImmobilier() {
    }

    /** Vrai si l'annonce est visible dans la recherche. */
    public boolean estDisponible() {
        return statut == StatutBien.DISPONIBLE;
    }

    /** Retrait du marche : l'annonce quitte la recherche. */
    public void archiver() {
        this.statut = StatutBien.ARCHIVE;
    }

    /** Une annonce de moins de 48 h porte le badge « NOUVEAU ». */
    public boolean estNouvelle() {
        return dateCreation != null
                && dateCreation.isAfter(java.time.LocalDateTime.now().minusHours(48));
    }

    /** Vrai si la position GPS est posee (carte fonctionnelle). */
    public boolean aLocalisation() {
        return latitude != null && longitude != null;
    }

    /** Photo principale (1re de la galerie) ou null. */
    public String photoPrincipale() {
        return photos.isEmpty() ? null : photos.get(0);
    }

    /** Prix au metre carre (0 si surface nulle). */
    public double prixParM2() {
        return (surface == null || surface <= 0 || prix == null)
                ? 0 : prix.doubleValue() / surface;
    }

    // --- Getters / Setters des attributs avances ---

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public java.util.List<String> getPhotos() { return photos; }
    public void setPhotos(java.util.List<String> photos) { this.photos = photos; }

    public java.util.Set<String> getEquipements() { return equipements; }
    public void setEquipements(java.util.Set<String> e) { this.equipements = e; }

    public Integer getNbSallesBain() { return nbSallesBain; }
    public void setNbSallesBain(Integer n) { this.nbSallesBain = n; }

    public Integer getEtage() { return etage; }
    public void setEtage(Integer etage) { this.etage = etage; }

    public Integer getAnneeConstruction() { return anneeConstruction; }
    public void setAnneeConstruction(Integer a) { this.anneeConstruction = a; }

    public int getVues() { return vues; }
    public void setVues(int vues) { this.vues = vues; }

    public Double getNoteDistance() { return noteDistance; }
    public void setNoteDistance(Double noteDistance) { this.noteDistance = noteDistance; }

    public boolean isCoupDeCoeur() { return coupDeCoeur; }
    public void setCoupDeCoeur(boolean c) { this.coupDeCoeur = c; }

    public boolean isVerifiee() { return verifiee; }
    public void setVerifiee(boolean v) { this.verifiee = v; }

    /** Appel par le controleur a chaque consultation de la fiche. */
    public void incrementerVue() { this.vues++; }

    /**
     * Lien WhatsApp direct : chiffres uniquement, indicatif tunisien
     * ajoute si le numero est local (8 chiffres).
     */
    public String lienWhatsApp() {
        if (whatsapp == null || whatsapp.isBlank()) {
            return null;
        }
        String chiffres = whatsapp.replaceAll("[^0-9]", "");
        if (chiffres.length() == 8) {
            chiffres = "216" + chiffres;
        }
        return "https://wa.me/" + chiffres;
    }

    /** Numero a afficher : WhatsApp s'il existe, sinon le telephone. */
    public String numeroAffiche() {
        return (whatsapp != null && !whatsapp.isBlank()) ? whatsapp : telephone;
    }

    // --- Getters / Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getPrix() { return prix; }
    public void setPrix(BigDecimal prix) { this.prix = prix; }

    public Double getSurface() { return surface; }
    public void setSurface(Double surface) { this.surface = surface; }

    public int getNbPieces() { return nbPieces; }
    public void setNbPieces(int nbPieces) { this.nbPieces = nbPieces; }

    public TypeBien getTypeBien() { return typeBien; }
    public void setTypeBien(TypeBien typeBien) { this.typeBien = typeBien; }

    public StatutBien getStatut() { return statut; }
    public void setStatut(StatutBien statut) { this.statut = statut; }

    public Adresse getAdresse() { return adresse; }
    public void setAdresse(Adresse adresse) { this.adresse = adresse; }

    public LocalDateTime getDateCreation() { return dateCreation; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getWhatsapp() { return whatsapp; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }

    public Utilisateur getProprietaire() { return proprietaire; }
    public void setProprietaire(Utilisateur proprietaire) { this.proprietaire = proprietaire; }

    @Override
    public String toString() {
        return "BienImmobilier{id=" + id + ", titre='" + titre + "', prix=" + prix
                + ", statut=" + statut + "}";
    }
}
