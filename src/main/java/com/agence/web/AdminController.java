package com.agence.web;

import com.agence.model.BienImmobilier;
import com.agence.model.Utilisateur;
import com.agence.model.enumeration.Role;
import com.agence.model.enumeration.StatutBien;
import com.agence.repository.BienImmobilierRepository;
import com.agence.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

/**
 * Espace administrateur — le gardien du site, JAMAIS un intermediaire
 * entre clients et proprietaires.
 *
 * <ul>
 *   <li>GET  /admin                 — tableau de bord (statistiques) ;</li>
 *   <li>POST /admin/annonces/{id}/archiver — moderation d'une annonce ;</li>
 *   <li>POST /admin/utilisateurs    — creation d'un compte (CLIENT /
 *        PROPRIETAIRE / ADMIN) ;</li>
 *   <li>POST /admin/utilisateurs/{id}/desactiver — bannissement ;</li>
 *   <li>GET  /admin/annonces        — toutes les annonces (moderation) ;</li>
 *   <li>GET  /admin/comptes         — tous les comptes.</li>
 * </ul>
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final BienImmobilierRepository biens;
    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder encodeur;
    private final com.agence.repository.SignalementRepository signalements;

    public AdminController(BienImmobilierRepository biens,
                           UtilisateurRepository utilisateurs,
                           PasswordEncoder encodeur,
                           com.agence.repository.SignalementRepository signalements) {
        this.biens = biens;
        this.utilisateurs = utilisateurs;
        this.encodeur = encodeur;
        this.signalements = signalements;
    }

    /** Tableau de bord : compteurs + annonces anciennes a relancer. */
    @GetMapping
    public String tableau(Model model) {
        model.addAttribute("totalAnnonces", biens.count());
        model.addAttribute("disponibles", biens.countByStatut(StatutBien.DISPONIBLE));
        model.addAttribute("louees", biens.countByStatut(StatutBien.LOUE));
        model.addAttribute("vendues", biens.countByStatut(StatutBien.VENDU));
        model.addAttribute("archivees", biens.countByStatut(StatutBien.ARCHIVE));
        model.addAttribute("totalComptes", utilisateurs.count());

        // Annonces DISPONIBLES publiees depuis plus de 30 jours (RG04)
        model.addAttribute("annoncesAnciennes", biens.findByStatutAndDateCreationBefore(
                StatutBien.DISPONIBLE, LocalDateTime.now().minusDays(30)));

        return "admin/tableau";
    }

    /** Creation d'un compte (F5.6) — le seul moyen d'ouvrir un compte ADMIN. */
    @PostMapping("/utilisateurs")
    public String creerUtilisateur(@RequestParam String nom,
                                   @RequestParam String email,
                                   @RequestParam String motDePasse,
                                   @RequestParam Role role,
                                   RedirectAttributes flash) {
        if (nom == null || nom.isBlank()) {
            flash.addFlashAttribute("erreur", "Le nom est obligatoire.");
            return "redirect:/admin";
        }
        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            flash.addFlashAttribute("erreur", "E-mail invalide.");
            return "redirect:/admin";
        }
        if (motDePasse == null || motDePasse.length() < 6) {
            flash.addFlashAttribute("erreur",
                    "Mot de passe : 6 caracteres minimum.");
            return "redirect:/admin";
        }
        if (utilisateurs.findByEmail(email).isPresent()) {
            flash.addFlashAttribute("erreur",
                    "Un compte existe deja avec cet e-mail.");
            return "redirect:/admin";
        }

        utilisateurs.save(new Utilisateur(nom.trim(), email.trim().toLowerCase(),
                encodeur.encode(motDePasse), role));
        flash.addFlashAttribute("succes",
                "Compte " + role + " cree avec succes.");
        return "redirect:/admin";
    }

    /** Desactivation d'un compte : l'utilisateur ne peut plus se connecter. */
    @PostMapping("/utilisateurs/{id}/desactiver")
    public String desactiverUtilisateur(@PathVariable Long id, RedirectAttributes flash) {
        Utilisateur u = utilisateurs.findById(id).orElse(null);
        if (u == null) {
            flash.addFlashAttribute("erreur", "Compte introuvable.");
        } else {
            u.setActif(false);
            utilisateurs.save(u);
            flash.addFlashAttribute("succes",
                    "Compte desactive : " + u.getNom() + " ne peut plus se connecter.");
        }
        return "redirect:/admin";
    }

    /** Activation d'un compte desactive. */
    @PostMapping("/utilisateurs/{id}/activer")
    public String activerUtilisateur(@PathVariable Long id, RedirectAttributes flash) {
        utilisateurs.findById(id).ifPresent(u -> {
            u.setActif(true);
            utilisateurs.save(u);
        });
        flash.addFlashAttribute("succes", "Compte reactive.");
        return "redirect:/admin";
    }

    /** Moderation : retirer une annonce du site. */
    @PostMapping("/annonces/{id}/archiver")
    public String archiverAnnonce(@PathVariable Long id, RedirectAttributes flash) {
        BienImmobilier bien = biens.findById(id).orElse(null);
        if (bien == null) {
            flash.addFlashAttribute("erreur", "Annonce introuvable.");
        } else {
            bien.archiver();
            biens.save(bien);
            flash.addFlashAttribute("succes",
                    "Annonce retiree de la publication : « " + bien.getTitre() + " ».");
        }
        return "redirect:/admin/annonces";
    }

    /** Toutes les annonces (moderation). */
    @GetMapping("/annonces")
    public String annonces(Model model) {
        model.addAttribute("annonces", biens.findAllByOrderByDateCreationDesc());
        model.addAttribute("nbSignalementsOuverts",
                signalements.countByStatut(com.agence.model.enumeration.StatutSignalement.OUVERT));
        return "admin/annonces";
    }

    /**
     * SIGNALEMENTS — gestion des annonces fausses / frauduleuses.
     * L'admin lit les signalements des utilisateurs et decide :
     * retirer l'annonce (fausse) ou rejeter le signalement.
     */
    @GetMapping("/signalements")
    public String signalements(Model model) {
        var ouverts = signalements.findByStatutOrderByDateSignalementDesc(
                com.agence.model.enumeration.StatutSignalement.OUVERT);
        var traites = signalements.findAllByOrderByDateSignalementDesc()
                .stream()
                .filter(s -> s.getStatut() != com.agence.model.enumeration.StatutSignalement.OUVERT)
                .toList();
        model.addAttribute("ouverts", ouverts);
        model.addAttribute("traites", traites);
        return "admin/signalements";
    }

    /** Traiter un signalement : l'annonce etait FAUSSE -> retrait. */
    @PostMapping("/signalements/{id}/retirer")
    public String retirerAnnonceSignalee(@PathVariable Long id, RedirectAttributes flash) {
        var s = signalements.findById(id).orElse(null);
        if (s == null) {
            flash.addFlashAttribute("erreur", "Signalement introuvable.");
            return "redirect:/admin/signalements";
        }
        // Retrait de l'annonce fausse (elle quitte la recherche)
        s.getBien().archiver();
        biens.save(s.getBien());
        s.setStatut(com.agence.model.enumeration.StatutSignalement.RETRAITE);
        signalements.save(s);
        flash.addFlashAttribute("succes",
                "Annonce « " + s.getBien().getTitre() + " » retiree du site (annonce fausse).");
        return "redirect:/admin/signalements";
    }

    /** Traiter un signalement : infondé -> l'annonce reste, on verifie. */
    @PostMapping("/signalements/{id}/rejeter")
    public String rejeterSignalement(@PathVariable Long id, RedirectAttributes flash) {
        var s = signalements.findById(id).orElse(null);
        if (s == null) {
            flash.addFlashAttribute("erreur", "Signalement introuvable.");
            return "redirect:/admin/signalements";
        }
        s.setStatut(com.agence.model.enumeration.StatutSignalement.REJETE);
        signalements.save(s);
        flash.addFlashAttribute("succes",
                "Signalement rejete — l'annonce reste en ligne.");
        return "redirect:/admin/signalements";
    }

    /** Verification admin : badge « ✅ Annonce verifiee » (anti-fraude). */
    @PostMapping("/annonces/{id}/verifier")
    public String basculerVerification(@PathVariable Long id, RedirectAttributes flash) {
        var bien = biens.findById(id).orElse(null);
        if (bien == null) {
            flash.addFlashAttribute("erreur", "Annonce introuvable.");
            return "redirect:/admin/annonces";
        }
        bien.setVerifiee(!bien.isVerifiee());
        biens.save(bien);
        flash.addFlashAttribute("succes", bien.isVerifiee()
                ? "Annonce marquee VERIFIEE — le badge s'affiche sur la fiche."
                : "Badge de verification retire.");
        return "redirect:/admin/annonces";
    }

    /** Tous les comptes. */
    @GetMapping("/comptes")
    public String comptes(Model model) {
        model.addAttribute("comptes", utilisateurs.findAllByOrderByNomAsc());
        return "admin/comptes";
    }
}
