package com.agence.web;

import com.agence.model.enumeration.TypeBien;
import com.agence.service.AnalyseService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * ESTIMATION EN LIGNE — outil public « Combien vaut mon bien ? » :
 * le proprietaire (ou le curieux) obtient une fourchette de prix
 * calculee sur le marche REEL des annonces en ligne de la ville.
 */
@Controller
public class EstimationController {

    private final AnalyseService analyse;

    public EstimationController(AnalyseService analyse) {
        this.analyse = analyse;
    }

    @GetMapping("/estimation")
    public String estimation(@RequestParam(required = false) TypeBien type,
                             @RequestParam(required = false) Double surface,
                             @RequestParam(required = false) String ville,
                             Model model) {
        model.addAttribute("types", TypeBien.values());
        model.addAttribute("type", type);
        model.addAttribute("surface", surface);
        model.addAttribute("ville", ville);

        if (type != null && surface != null && surface > 0) {
            try {
                AnalyseService.Estimation e = analyse.estimer(type, surface, ville);
                model.addAttribute("estimation", e);
            } catch (RuntimeException ex) {
                model.addAttribute("erreur", ex.getMessage());
            }
        }
        return "estimation";
    }
}
