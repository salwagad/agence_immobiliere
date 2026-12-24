package com.agence.web;

import com.agence.model.BienImmobilier;
import com.agence.model.Message;
import com.agence.model.Utilisateur;
import com.agence.repository.BienImmobilierRepository;
import com.agence.repository.UtilisateurRepository;
import com.agence.service.MessageService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Messagerie interne — CONTACT DIRECT entre le visiteur et le
 * proprietaire de l'annonce (aucun intermediaire).
 *
 * <ul>
 *   <li>GET  /messages                 — boite aux lettres (fils + non-lus) ;</li>
 *   <li>GET  /messages/bien/{id}       — fil de discussion d'une annonce ;</li>
 *   <li>POST /messages/bien/{id}       — envoi d'un message au proprietaire
 *        (ou reponse du proprietaire au client) ;</li>
 * </ul>
 *
 * <p>Un fil est ouvert = les messages recus deviennent « lus ».</p>
 */
@Controller
@RequestMapping("/messages")
public class MessageController {

    private final MessageService messages;
    private final BienImmobilierRepository biens;
    private final UtilisateurRepository utilisateurs;
    private final com.agence.service.StorageService stockage;

    public MessageController(MessageService messages,
                             BienImmobilierRepository biens,
                             UtilisateurRepository utilisateurs,
                             com.agence.service.StorageService stockage) {
        this.messages = messages;
        this.biens = biens;
        this.utilisateurs = utilisateurs;
        this.stockage = stockage;
    }

    /** Boite aux lettres : une ligne par conversation. */
    @GetMapping
    public String boite(Model model) {
        Utilisateur moi = connecte();
        model.addAttribute("conversations", messages.boiteAuxLettres(moi.getId()));
        return "messagerie/boite";
    }

    /** Fil de discussion autour d'une annonce. */
    @GetMapping("/bien/{bienId}")
    public String fil(@PathVariable Long bienId,
                      @RequestParam Long avec, Model model,
                      RedirectAttributes flash) {
        Utilisateur moi = connecte();
        BienImmobilier bien = biens.findById(bienId).orElse(null);
        Utilisateur autre = utilisateurs.findById(avec).orElse(null);

        if (bien == null || autre == null) {
            flash.addFlashAttribute("erreur", "Conversation introuvable.");
            return "redirect:/messages";
        }

        messages.marquerCommeLus(moi.getId(), autre.getId(), bienId);

        model.addAttribute("bien", bien);
        model.addAttribute("autre", autre);
        model.addAttribute("estProprietaire",
                moi.getId().equals(bien.getProprietaire().getId()));
        model.addAttribute("fil", messages.conversation(bienId, moi.getId(), autre.getId()));
        return "messagerie/fil";
    }

    /** Envoi d'un message (texte et/ou photo) dans le fil. */
    @PostMapping("/bien/{bienId}")
    public String envoyer(@PathVariable Long bienId,
                          @RequestParam Long avec,
                          @RequestParam(required = false) String contenu,
                          @RequestParam(value = "photo", required = false)
                          org.springframework.web.multipart.MultipartFile photo,
                          RedirectAttributes flash) {
        Utilisateur moi = connecte();
        BienImmobilier bien = biens.findById(bienId).orElse(null);
        Utilisateur autre = utilisateurs.findById(avec).orElse(null);

        if (bien == null || autre == null) {
            flash.addFlashAttribute("erreur", "Conversation introuvable.");
            return "redirect:/messages";
        }

        try {
            String image = null;
            if (photo != null && !photo.isEmpty()) {
                image = stockage.enregistrer(photo, "messages");
            }
            messages.envoyer(moi, autre, bien, contenu, image);
        } catch (RuntimeException e) {
            flash.addFlashAttribute("erreur",
                    e.getMessage() != null ? e.getMessage() : "Envoi impossible.");
        }
        return "redirect:/messages/bien/" + bienId + "?avec=" + avec;
    }

    private Utilisateur connecte() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return utilisateurs.findByEmail(auth.getName())
                .orElseThrow(() -> new IllegalStateException("Compte introuvable."));
    }
}
