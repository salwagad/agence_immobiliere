package com.agence.web;

import com.agence.model.BienImmobilier;
import com.agence.model.Utilisateur;
import com.agence.model.enumeration.StatutBien;
import com.agence.model.enumeration.TypeBien;
import com.agence.repository.MessageRepository;
import com.agence.service.BienService;
import com.agence.service.StorageService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * Espace PROPRIETAIRE — publication AVANCEE sans intermediaire :
 *
 * <ul>
 *   <li>GET  /proprietaire                 — mes annonces + statistiques
 *        (vues, messages recus, coups de coeur) ;</li>
 *   <li>GET  /proprietaire/biens/new       — formulaire avance :
 *        photos (1 a 8), position exacte sur la carte, equipements,
 *        caracteristiques precises ;</li>
 *   <li>POST /proprietaire/biens           — publication ;</li>
 *   <li>POST /proprietaire/biens/{id}      — modification ;</li>
 *   <li>POST /proprietaire/biens/{id}/statut — louee / vendue / retiree ;</li>
 *   <li>POST /proprietaire/biens/{id}/coups-de-coeur — badge vedette.</li>
 * </ul>
 */
@Controller
@RequestMapping("/proprietaire")
public class ProprietaireController {

    /** Liste des equipements proposes dans le formulaire. */
    public static final String[] EQUIPEMENTS = {
            "Ascenseur", "Parking", "Climatisation", "Meublé", "Piscine",
            "Jardin", "Garage", "Garde-corps", "Proche école", "Proche transport",
            "Fibre optique", "Interphone", "Chauffage", "Terrasse", "Cave"
    };

    private final BienService biens;
    private final com.agence.repository.UtilisateurRepository utilisateurs;
    private final MessageRepository messages;
    private final StorageService stockage;

    public ProprietaireController(BienService biens,
                                  com.agence.repository.UtilisateurRepository utilisateurs,
                                  MessageRepository messages,
                                  StorageService stockage) {
        this.biens = biens;
        this.utilisateurs = utilisateurs;
        this.messages = messages;
        this.stockage = stockage;
    }

    /** Mes annonces + statistiques personnelle. */
    @GetMapping
    public String mesAnnonces(Model model) {
        Utilisateur moi = connecte();
        List<BienImmobilier> annonces = biens.annoncesDuProprietaire(moi.getId());

        long totalVues = annonces.stream().mapToInt(BienImmobilier::getVues).sum();
        long messagesRecus = messages.countByDestinataireId(moi.getId());
        long nonLus = messages.countByDestinataireIdAndLuFalse(moi.getId());
        long coupsDeCoeur = annonces.stream().filter(BienImmobilier::isCoupDeCoeur).count();

        model.addAttribute("annonces", annonces);
        model.addAttribute("totalVues", totalVues);
        model.addAttribute("messagesRecus", messagesRecus);
        model.addAttribute("nonLusRecus", nonLus);
        model.addAttribute("coupsDeCoeur", coupsDeCoeur);
        model.addAttribute("types", TypeBien.values());
        model.addAttribute("equipementsDisponibles", EQUIPEMENTS);
        return "proprietaire/espace";
    }

    /** Formulaire de publication avancee. */
    @GetMapping("/biens/new")
    public String nouveauFormulaire(Model model) {
        model.addAttribute("bien", new BienImmobilier());
        model.addAttribute("mode", "nouveau");
        model.addAttribute("types", TypeBien.values());
        model.addAttribute("equipementsDisponibles", EQUIPEMENTS);
        return "proprietaire/form";
    }

    @GetMapping("/biens/{id}/modifier")
    public String formulaireModification(@PathVariable Long id, Model model,
                                         RedirectAttributes flash) {
        BienImmobilier bien = biens.charger(id);
        if (!bien.getProprietaire().getId().equals(connecte().getId())) {
            flash.addFlashAttribute("erreur", "Vous ne pouvez gerer que vos annonces.");
            return "redirect:/proprietaire";
        }
        model.addAttribute("bien", bien);
        model.addAttribute("mode", "modification");
        model.addAttribute("types", TypeBien.values());
        model.addAttribute("equipementsDisponibles", EQUIPEMENTS);
        return "proprietaire/form";
    }

    /** Publication avec photos, position GPS et equipements. */
    @PostMapping("/biens")
    public String publier(@ModelAttribute BienImmobilier bien,
                          @RequestParam(value = "fichiers", required = false)
                          MultipartFile[] fichiers,
                          RedirectAttributes flash) {
        String erreur = valider(bien, fichiers, true);
        if (erreur != null) {
            flash.addFlashAttribute("erreur", erreur);
            return "redirect:/proprietaire/biens/new";
        }
        try {
            bien.setStatut(StatutBien.DISPONIBLE);
            bien.setPhotos(televerser(fichiers));
            biens.creer(bien, connecte());
            flash.addFlashAttribute("succes",
                    "Annonce publiee avec "
                    + bien.getPhotos().size() + " photo(s) — visible immediatement.");
        } catch (RuntimeException e) {
            flash.addFlashAttribute("erreur", message(e));
            return "redirect:/proprietaire/biens/new";
        }
        return "redirect:/proprietaire";
    }

    /** Modification : conserve les photos existantes et ajoute les nouvelles. */
    @PostMapping("/biens/{id}")
    public String modifier(@PathVariable Long id,
                           @ModelAttribute BienImmobilier bien,
                           @RequestParam(value = "fichiers", required = false)
                           MultipartFile[] fichiers,
                           RedirectAttributes flash) {
        bien.setId(id);
        String erreur = valider(bien, fichiers, false);
        if (erreur != null) {
            flash.addFlashAttribute("erreur", erreur);
            return "redirect:/proprietaire/biens/" + id + "/modifier";
        }
        try {
            // on part des photos deja en ligne puis on ajoute les nouvelles
            BienImmobilier existant = biens.charger(id);
            List<String> combinees = new java.util.ArrayList<>(existant.getPhotos());
            combinees.addAll(televerser(fichiers));
            if (combinees.size() > 8) {
                throw new IllegalArgumentException("8 photos maximum par annonce.");
            }
            bien.setPhotos(combinees);
            biens.modifier(bien, connecte());
            flash.addFlashAttribute("succes", "Annonce mise a jour.");
        } catch (RuntimeException e) {
            flash.addFlashAttribute("erreur", message(e));
        }
        return "redirect:/proprietaire";
    }

    /** Changement de statut : l'annonce conclue quitte la recherche. */
    @PostMapping("/biens/{id}/statut")
    public String changerStatut(@PathVariable Long id,
                                @RequestParam StatutBien statut,
                                RedirectAttributes flash) {
        try {
            biens.changerStatut(id, statut, connecte());
            String effet = statut == StatutBien.DISPONIBLE
                    ? "remise en ligne dans la recherche."
                    : (statut == StatutBien.ARCHIVE
                        ? "retiree du marche."
                        : "conclue — l'annonce n'apparait plus dans la recherche.");
            flash.addFlashAttribute("succes", "Annonce " + effet);
        } catch (RuntimeException e) {
            flash.addFlashAttribute("erreur", message(e));
        }
        return "redirect:/proprietaire";
    }

    /** Badge « Coup de coeur » : l'annonce vedette du proprietaire. */
    @PostMapping("/biens/{id}/coups-de-coeur")
    public String coupDeCoeur(@PathVariable Long id, RedirectAttributes flash) {
        try {
            biens.basculerCoupDeCoeur(id, connecte());
            flash.addFlashAttribute("succes", "Badge mis a jour.");
        } catch (RuntimeException e) {
            flash.addFlashAttribute("erreur", message(e));
        }
        return "redirect:/proprietaire";
    }

    // --- Utilitaires ---

    /** Validation commune publication / modification. */
    private String valider(BienImmobilier bien, MultipartFile[] fichiers, boolean creation) {
        if (bien.getTitre() == null || bien.getTitre().isBlank()) {
            return "Le titre est obligatoire.";
        }
        if (bien.getPrix() == null || bien.getPrix().compareTo(BigDecimal.ZERO) <= 0) {
            return "Le prix doit etre strictement positif.";
        }
        if (bien.getSurface() == null || bien.getSurface() <= 0) {
            return "La surface doit etre strictement positive.";
        }
        if (bien.getTelephone() == null || bien.getTelephone().isBlank()) {
            return "Le telephone est obligatoire : c'est le contact direct des acheteurs.";
        }
        if (bien.getAdresse() == null || bien.getAdresse().getVille() == null
                || bien.getAdresse().getVille().isBlank()) {
            return "La ville est obligatoire.";
        }
        if (bien.getLatitude() == null || bien.getLongitude() == null) {
            return "Posez la position exacte de votre bien sur la carte (clic sur la carte).";
        }
        boolean aPhoto = (bien.getPhotos() != null && !bien.getPhotos().isEmpty())
                || (fichiers != null && java.util.Arrays.stream(fichiers)
                        .anyMatch(f -> f != null && !f.isEmpty()));
        if (creation && !aPhoto) {
            return "Ajoutez au moins 1 photo : les annonces avec photos sont 10x plus consultees.";
        }
        return null;
    }

    /** Enregistre les images envoyees et retourne leurs chemins. */
    private List<String> televerser(MultipartFile[] fichiers) {
        List<String> chemins = new java.util.ArrayList<>();
        if (fichiers == null) return chemins;
        for (MultipartFile f : fichiers) {
            if (f == null || f.isEmpty()) continue;
            if (chemins.size() >= 8) {
                throw new IllegalArgumentException("8 photos maximum par annonce.");
            }
            chemins.add(stockage.enregistrer(f, "biens"));
        }
        return chemins;
    }

    private Utilisateur connecte() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return utilisateurs.findByEmail(auth.getName())
                .orElseThrow(() -> new IllegalStateException("Compte introuvable."));
    }

    private String message(RuntimeException e) {
        return e.getMessage() != null ? e.getMessage() : "Operation impossible.";
    }
}
