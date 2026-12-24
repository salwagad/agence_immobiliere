package com.agence.web;

import com.agence.model.Utilisateur;
import com.agence.model.enumeration.Role;
import com.agence.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Inscription publique — CHOIX DU PROFIL des l'inscription :
 *
 * <ul>
 *   <li><b>PROPRIETAIRE</b> : « j'ai une maison a louer/vendre, je la
 *       publie » — il gere ensuite lui-meme ses annonces ;</li>
 *   <li><b>CLIENT</b> : il cherche un bien et contacte directement le
 *       vendeur (appel, WhatsApp ou messagerie).</li>
 * </ul>
 *
 * <p>Aucun intermediaire : le role est choisi par l'inscrit lui-meme.
 * Le role ADMIN n'est jamais attribuable ici (seul un admin en cree).</p>
 *
 * <p>Mot de passe hache (BCrypt) avant persistance — jamais en clair.</p>
 */
@Controller
public class AuthController {

    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder encodeur;

    public AuthController(UtilisateurRepository utilisateurs, PasswordEncoder encodeur) {
        this.utilisateurs = utilisateurs;
        this.encodeur = encodeur;
    }

    /** Formulaire d'inscription (page publique). */
    @GetMapping("/inscription")
    public String formulaire() {
        return "inscription";
    }

    /** Enregistrement du nouveau compte (PROPRIETAIRE ou CLIENT). */
    @PostMapping("/inscription")
    public String inscrire(@RequestParam String profil,
                           @RequestParam String nom,
                           @RequestParam String email,
                           @RequestParam String motDePasse,
                           @RequestParam String confirmation,
                           RedirectAttributes flash) {
        Role role;
        if ("PROPRIETAIRE".equals(profil)) {
            role = Role.PROPRIETAIRE;
        } else if ("CLIENT".equals(profil)) {
            role = Role.CLIENT;
        } else {
            flash.addFlashAttribute("erreur", "Choisissez votre profil.");
            return "redirect:/inscription";
        }

        if (nom == null || nom.isBlank()) {
            flash.addFlashAttribute("erreur", "Le nom est obligatoire.");
            return "redirect:/inscription";
        }
        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            flash.addFlashAttribute("erreur", "Format d'e-mail invalide.");
            return "redirect:/inscription";
        }
        if (motDePasse == null || motDePasse.length() < 6) {
            flash.addFlashAttribute("erreur",
                    "Le mot de passe doit contenir au moins 6 caracteres.");
            return "redirect:/inscription";
        }
        if (!motDePasse.equals(confirmation)) {
            flash.addFlashAttribute("erreur",
                    "Les deux mots de passe ne correspondent pas.");
            return "redirect:/inscription";
        }
        if (utilisateurs.findByEmail(email).isPresent()) {
            flash.addFlashAttribute("erreur",
                    "Un compte existe deja avec cet e-mail.");
            return "redirect:/inscription";
        }

        utilisateurs.save(new Utilisateur(nom.trim(), email.trim().toLowerCase(),
                encodeur.encode(motDePasse), role));

        flash.addFlashAttribute("succes",
                "Compte cree avec succes — vous pouvez vous connecter.");
        return "redirect:/login";
    }
}
