package com.agence.web;

import com.agence.model.Favori;
import com.agence.model.Utilisateur;
import com.agence.repository.FavoriRepository;
import com.agence.repository.UtilisateurRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Favoris (⭐) : la selection de coups de coeur de l'utilisateur.
 */
@Controller
public class FavoriController {

    private final FavoriRepository favoris;
    private final UtilisateurRepository utilisateurs;

    public FavoriController(FavoriRepository favoris, UtilisateurRepository utilisateurs) {
        this.favoris = favoris;
        this.utilisateurs = utilisateurs;
    }

    @GetMapping("/favoris")
    public String mesFavoris(Model model) {
        Utilisateur moi = connecte();
        if (moi == null) return "redirect:/login";
        model.addAttribute("favoris", favoris.findByUtilisateurIdOrderByDateAjoutDesc(moi.getId()));
        return "favoris";
    }

    @PostMapping("/favoris/{id}/retirer")
    public String retirer(@PathVariable Long id, RedirectAttributes flash) {
        Utilisateur moi = connecte();
        favoris.findById(id).ifPresent(f -> {
            if (f.getUtilisateur().getId().equals(moi.getId())) {
                favoris.delete(f);
            }
        });
        flash.addFlashAttribute("succes", "Annonce retiree de vos favoris.");
        return "redirect:/favoris";
    }

    private Utilisateur connecte() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        return utilisateurs.findByEmail(auth.getName()).orElse(null);
    }
}
