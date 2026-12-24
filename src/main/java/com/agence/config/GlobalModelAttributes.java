package com.agence.config;

import com.agence.model.Utilisateur;
import com.agence.model.enumeration.StatutSignalement;
import com.agence.repository.MessageRepository;
import com.agence.repository.SignalementRepository;
import com.agence.repository.UtilisateurRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Attributs partages par TOUTES les pages (bandeau) :
 * le nombre de messages non lus affiche sur le lien « 💬 Messages »
 * et le nombre de signalements ouverts pour l'admin.
 */
@ControllerAdvice
public class GlobalModelAttributes {

    private final UtilisateurRepository utilisateurs;
    private final MessageRepository messages;
    private final SignalementRepository signalements;

    public GlobalModelAttributes(UtilisateurRepository utilisateurs,
                                 MessageRepository messages,
                                 SignalementRepository signalements) {
        this.utilisateurs = utilisateurs;
        this.messages = messages;
        this.signalements = signalements;
    }

    @ModelAttribute
    public void attributsGlobaux(org.springframework.ui.Model model) {
        model.addAttribute("nonLues", 0L);
        model.addAttribute("connecte", false);
        model.addAttribute("estProprietaire", false);
        model.addAttribute("estAdmin", false);
        model.addAttribute("nbSignalementsOuverts",
                signalements.countByStatut(StatutSignalement.OUVERT));

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetails)) {
            return; // visiteur anonyme
        }
        Utilisateur moi = utilisateurs.findByEmail(auth.getName()).orElse(null);
        if (moi != null) {
            model.addAttribute("connecte", true);
            model.addAttribute("estProprietaire", moi.estProprietaire());
            model.addAttribute("estAdmin", moi.estAdmin());
            model.addAttribute("nonLues", messages.countByDestinataireIdAndLuFalse(moi.getId()));
        }
    }
}
