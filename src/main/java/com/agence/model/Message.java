package com.agence.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Message de la messagerie interne (table {@code message}).
 *
 * <p>CONTACT DIRECT sans intermediaire : un client ecrit au
 * proprietaire d'une annonce (appel / WhatsApp restent possibles
 * depuis la fiche). Chaque fil est rattache a UNE annonce, ce qui
 * donne le contexte de la conversation.</p>
 *
 * <ul>
 *   <li>expediteur / destinataire : les deux participants ;</li>
 *   <li>lu : passe a true quand le destinataire ouvre la conversation
 *       (compteur de messages non lus) ;</li>
 *   <li>tout message est horodate (traçabilité).</li>
 * </ul>
 */
@Entity
@Table(name = "message")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "expediteur_id", nullable = false)
    private Utilisateur expediteur;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "destinataire_id", nullable = false)
    private Utilisateur destinataire;

    /** L'annonce qui fait le sujet de la conversation. */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "bien_id", nullable = false)
    private BienImmobilier bien;

    /** Texte du message — optionnel si une photo est jointe (max 500). */
    @Size(max = 500, message = "500 caracteres maximum")
    @Column(length = 500)
    private String contenu;

    /**
     * PHOTO jointe au message (chemin sous /uploads/messages/).
     * L'image et le texte sont optionnels mais il faut au moins l'un des deux.
     */
    @Column(length = 255)
    private String image;

    @Column(nullable = false)
    private LocalDateTime dateEnvoi = LocalDateTime.now();

    private boolean lu = false;

    public Message() {
    }

    public Message(Utilisateur expediteur, Utilisateur destinataire,
                   BienImmobilier bien, String contenu) {
        this.expediteur = expediteur;
        this.destinataire = destinataire;
        this.bien = bien;
        this.contenu = contenu;
    }

    /** Vrai si le message contient au moins un contenu ou une image. */
    public boolean estVide() {
        return (contenu == null || contenu.isBlank())
                && (image == null || image.isBlank());
    }

    // --- Getters / Setters ---

    public Long getId() { return id; }

    public Utilisateur getExpediteur() { return expediteur; }
    public void setExpediteur(Utilisateur expediteur) { this.expediteur = expediteur; }

    public Utilisateur getDestinataire() { return destinataire; }
    public void setDestinataire(Utilisateur destinataire) { this.destinataire = destinataire; }

    public BienImmobilier getBien() { return bien; }
    public void setBien(BienImmobilier bien) { this.bien = bien; }

    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public LocalDateTime getDateEnvoi() { return dateEnvoi; }

    public boolean isLu() { return lu; }
    public void setLu(boolean lu) { this.lu = lu; }
}
