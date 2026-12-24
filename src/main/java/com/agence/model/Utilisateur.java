package com.agence.model;

import com.agence.model.enumeration.Role;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

/**
 * Compte utilisateur (table {@code utilisateur}, §4.4).
 *
 * <p>Porte le role d'acces (RG15 / RBAC §3.5). Le mot de passe est stocke
 * sous forme de hash (RG14 : jamais en clair) — hachage effectue par
 * {@code PasswordEncoder} au moment de la creation.</p>
 */
@Entity
@Table(name = "utilisateur")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le nom est obligatoire")
    @Column(nullable = false)
    private String nom;

    @Email(message = "Format d'e-mail invalide")
    @NotBlank(message = "L'e-mail est obligatoire")
    @Column(nullable = false, unique = true)
    private String email;

    /** Hash irreversible (RG14) — jamais le mot de passe en clair. */
    @NotBlank
    @Column(nullable = false)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    private boolean actif = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dateInscription = LocalDateTime.now();

    public Utilisateur() {
    }

    public Utilisateur(String nom, String email, String motDePasse, Role role) {
        this.nom = nom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.role = role;
    }

    public boolean estAdmin() { return role == Role.ADMIN; }
    public boolean estProprietaire() { return role == Role.PROPRIETAIRE; }
    public boolean estClient() { return role == Role.CLIENT; }

    // --- Getters / Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public LocalDateTime getDateInscription() { return dateInscription; }

    @Override
    public String toString() {
        return "Utilisateur{id=" + id + ", nom='" + nom + "', role=" + role + "}";
    }
}
