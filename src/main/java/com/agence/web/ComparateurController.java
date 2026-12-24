package com.agence.web;

import com.agence.model.BienImmobilier;
import com.agence.service.AnalyseService;
import com.agence.service.BienService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * COMPARATEUR DE BIENS — coche 2 a 4 annonces dans les resultats de
 * recherche et compare-les cote a cote : prix, surface, prix/m²,
 * equipements, fiabilite — avec un VERDICT « meilleure affaire ».
 */
@Controller
public class ComparateurController {

    public static final int MAX = 4;

    private final BienService biens;
    private final AnalyseService analyse;

    public ComparateurController(BienService biens, AnalyseService analyse) {
        this.biens = biens;
        this.analyse = analyse;
    }

    @GetMapping("/comparateur")
    public String comparer(@RequestParam(required = false, defaultValue = "") String ids,
                           Model model) {
        List<BienImmobilier> selection = Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(s -> s.matches("\\d+"))
                .map(Long::parseLong)
                .distinct()
                .limit(MAX)
                .map(biens::charger)
                .toList();

        if (selection.size() < 2) {
            model.addAttribute("erreur",
                    "Cochez au moins 2 annonces pour comparer (4 maximum).");
            model.addAttribute("selection", selection);
            return "comparateur";
        }

        double meilleurPm2 = selection.stream()
                .mapToDouble(BienImmobilier::prixParM2).filter(x -> x > 0)
                .min().orElse(0);
        double moyenne = analyse.moyenneM2(selection);

        Map<Long, Integer> notes = new LinkedHashMap<>();
        Map<Long, Integer> scoresExactitude = new LinkedHashMap<>();
        for (BienImmobilier b : selection) {
            notes.put(b.getId(), analyse.noteBien(b, meilleurPm2, moyenne));
            scoresExactitude.put(b.getId(), analyse.exactitude(b).score());
        }

        model.addAttribute("selection", selection);
        model.addAttribute("notes", notes);
        model.addAttribute("scoresExactitude", scoresExactitude);
        model.addAttribute("verdict", analyse.verdictComparateur(selection));
        model.addAttribute("moyenneM2", Math.round(moyenne));
        return "comparateur";
    }
}
