package com.agence.web;

import com.agence.model.BienImmobilier;
import com.agence.model.Favori;
import com.agence.model.Signalement;
import com.agence.model.Utilisateur;
import com.agence.model.enumeration.MotifSignalement;
import com.agence.repository.FavoriRepository;
import com.agence.repository.SignalementRepository;
import com.agence.repository.UtilisateurRepository;
import com.agence.service.AnalyseService;
import com.agence.service.BienService;
import com.agence.service.RechercheService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Fiche detaillee d'une annonce — CONTACT DIRECT + OUTILS D'AIDE A LA DECISION.
 *
 * <ul>
 *   <li>galerie de photos + carte Leaflet de la position exacte ;</li>
 *   <li>radar de prix (bonne affaire vs marche de la ville) ;</li>
 *   <li>score d'exactitude 0-100 (anti-fraude) ;</li>
 *   <li>historique du prix (courbe + badge « prix en baisse ») ;</li>
 *   <li>simulateur de mensualite de credit ;</li>
 *   <li>favori (⭐) et signalement (🚩) ;</li>
 *   <li>contact direct : appel, WhatsApp, messagerie.</li>
 * </ul>
 */
@Controller
public class BienController {

    private final BienService biens;
    private final RechercheService recherche;
    private final AnalyseService analyse;
    private final UtilisateurRepository utilisateurs;
    private final FavoriRepository favoris;
    private final SignalementRepository signalements;

    public BienController(BienService biens, RechercheService recherche,
                          AnalyseService analyse, UtilisateurRepository utilisateurs,
                          FavoriRepository favoris, SignalementRepository signalements) {
        this.biens = biens;
        this.recherche = recherche;
        this.analyse = analyse;
        this.utilisateurs = utilisateurs;
        this.favoris = favoris;
        this.signalements = signalements;
    }

    @GetMapping("/biens/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        BienImmobilier bien = biens.charger(id);

        // Compteur de vues (statistiques du proprietaire)
        biens.incrementerVue(id);

        // Autres annonces de meme ville
        var memes = recherche.rechercher(bien.getAdresse().getVille(),
                        null, null, null, null)
                .stream()
                .filter(b -> !b.getId().equals(id))
                .limit(3)
                .toList();

        Utilisateur moi = utilisateurConnecte();
        boolean estProprietaireDeLAnnonce = moi != null
                && bien.getProprietaire() != null
                && bien.getProprietaire().getId().equals(moi.getId());

        model.addAttribute("bien", bien);
        model.addAttribute("memesVille", memes);
        model.addAttribute("moi", moi);
        model.addAttribute("estProprietaireDeLAnnonce", estProprietaireDeLAnnonce);
        model.addAttribute("peutEcrire", moi != null && !estProprietaireDeLAnnonce);
        model.addAttribute("connecteFiche", moi != null);

        // --- Outils d'aide a la decision ---
        model.addAttribute("radar", analyse.radar(bien));
        model.addAttribute("exactitude", analyse.exactitude(bien));
        var hist = biens.historiquePrix(id);
        model.addAttribute("historiquePrix", hist);
        model.addAttribute("prixHistorique",
                hist.stream().map(h -> h.getPrix().doubleValue()).toList());
        model.addAttribute("datesHistorique",
                hist.stream().map(h -> h.getDate().toLocalDate().toString()).toList());
        model.addAttribute("prixEnBaisse", biens.prixEnBaisse(id));
        model.addAttribute("memesSignalements",
                signalements.countByBienId(id));

        // Favori de l'utilisateur connecte
        boolean estFavori = moi != null && favoris.existsByUtilisateurIdAndBienId(moi.getId(), id);
        model.addAttribute("estFavori", estFavori);

        model.addAttribute("motifs", MotifSignalement.values());
        return "bien";
    }

    /** Ajout / retrait des favoris (⭐ coups de coeur de l'utilisateur). */
    @PostMapping("/biens/{id}/favori")
    public String basculerFavori(@PathVariable Long id, RedirectAttributes flash) {
        Utilisateur moi = utilisateurConnecte();
        if (moi == null) {
            return "redirect:/login";
        }
        BienImmobilier bien = biens.charger(id);
        if (favoris.existsByUtilisateurIdAndBienId(moi.getId(), id)) {
            favoris.deleteByUtilisateurIdAndBienId(moi.getId(), id);
            flash.addFlashAttribute("succes", "Annonce retiree de vos favoris.");
        } else {
            favoris.save(new Favori(moi, bien));
            flash.addFlashAttribute("succes", "⭐ Annonce ajoutee a vos favoris !");
        }
        return "redirect:/biens/" + id;
    }

    /** Signalement d'une annonce suspecte (anti-fraude). */
    @PostMapping("/biens/{id}/signaler")
    public String signaler(@PathVariable Long id,
                           @RequestParam MotifSignalement motif,
                           @RequestParam(required = false) String commentaire,
                           RedirectAttributes flash) {
        Utilisateur moi = utilisateurConnecte();
        if (moi == null) {
            return "redirect:/login";
        }
        BienImmobilier bien = biens.charger(id);
        if (bien.getProprietaire() != null
                && bien.getProprietaire().getId().equals(moi.getId())) {
            flash.addFlashAttribute("erreur",
                    "Vous ne pouvez pas signaler votre propre annonce.");
            return "redirect:/biens/" + id;
        }
        signalements.save(new Signalement(bien, moi, motif, commentaire));
        flash.addFlashAttribute("succes",
                "🚩 Signalement transmis a l'administrateur — merci de veiller a la fiabilite du site.");
        return "redirect:/biens/" + id;
    }

    private Utilisateur utilisateurConnecte() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        return utilisateurs.findByEmail(auth.getName()).orElse(null);
    }
}
