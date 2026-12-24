package com.agence.web;

import com.agence.model.enumeration.TypeBien;
import com.agence.service.AnalyseService;
import com.agence.service.AssistantService;
import com.agence.service.AssistantService.Profil;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

/**
 * ASSISTANT DE CHOIX — aide le client a trouver LE bon bien :
 * budget + ville + profil → top 3 avec les raisons de chaque
 * recommandation (« pourquoi ce bien ? »).
 */
@Controller
public class AssistantController {

    private final AssistantService assistant;
    private final AnalyseService analyse;

    public AssistantController(AssistantService assistant, AnalyseService analyse) {
        this.assistant = assistant;
        this.analyse = analyse;
    }

    /** Formulaire (3 questions). */
    @GetMapping("/assistant")
    public String formulaire(Model model) {
        model.addAttribute("profils", Profil.values());
        model.addAttribute("types", TypeBien.values());
        return "assistant";
    }

    /** Resultats : le classement personnalise. */
    @GetMapping("/assistant/choisir")
    public String choisir(@RequestParam(required = false) BigDecimal budgetMax,
                          @RequestParam(required = false) String ville,
                          @RequestParam(required = false) Profil profil,
                          Model model) {
        model.addAttribute("profils", Profil.values());
        model.addAttribute("types", TypeBien.values());
        model.addAttribute("budgetMax", budgetMax);
        model.addAttribute("ville", ville);
        model.addAttribute("profil", profil);

        if (budgetMax == null && (ville == null || ville.isBlank())) {
            model.addAttribute("erreur",
                    "Indiquez au moins votre budget ou votre ville pour lancer l'assistant.");
            return "assistant";
        }

        List<AssistantService.Recommandation> top =
                assistant.recommander(budgetMax, ville, profil, 3);

        model.addAttribute("recommandations", top);
        if (top.isEmpty()) {
            model.addAttribute("vide",
                    "Aucune annonce ne correspond — elargissez votre budget ou votre ville.");
        } else {
            // Marche de reference affiche sous le classement
            double moyenne = analyse.moyenneM2(
                    top.stream().map(AssistantService.Recommandation::bien).toList());
            model.addAttribute("moyenneMarche", Math.round(moyenne));
        }
        return "assistant";
    }
}
