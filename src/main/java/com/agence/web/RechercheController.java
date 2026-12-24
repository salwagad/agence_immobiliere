package com.agence.web;

import com.agence.model.BienImmobilier;
import com.agence.model.RechercheEnregistree;
import com.agence.model.Utilisateur;
import com.agence.model.enumeration.TypeBien;
import com.agence.repository.RechercheEnregistreeRepository;
import com.agence.repository.UtilisateurRepository;
import com.agence.service.RechercheService;
import com.agence.service.RechercheService.Filtre;
import com.agence.service.RechercheService.Tri;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * Recherche AVANCEE (F3.1+) :
 *
 * <ul>
 *   <li>filtres : ville, budget, type, pièces, <b>surface min</b> ;</li>
 *   <li><b>recherche geographique</b> : « les biens les plus proches
 *       d'un point » avec rayon en km (tri par distance) ;</li>
 *   <li>tris : prix, surface, prix/m², ancienneté, distance ;</li>
 *   <li><b>vue complète</b> : liste + carte des résultats ;</li>
 *   <li><b>enregistrer la recherche</b> = alerte e-mail automatique.</li>
 * </ul>
 */
@Controller
public class RechercheController {

    private final RechercheService recherche;
    private final RechercheEnregistreeRepository recherches;
    private final UtilisateurRepository utilisateurs;

    public RechercheController(RechercheService recherche,
                               RechercheEnregistreeRepository recherches,
                               UtilisateurRepository utilisateurs) {
        this.recherche = recherche;
        this.recherches = recherches;
        this.utilisateurs = utilisateurs;
    }

    @GetMapping("/recherche")
    public String rechercher(@RequestParam(required = false) String ville,
                             @RequestParam(required = false) BigDecimal prixMin,
                             @RequestParam(required = false) BigDecimal prixMax,
                             @RequestParam(required = false) TypeBien typeBien,
                             @RequestParam(required = false) Integer nbPiecesMin,
                             @RequestParam(required = false) Integer surfaceMin,
                             @RequestParam(required = false) Double lat,
                             @RequestParam(required = false) Double lng,
                             @RequestParam(required = false) Integer rayon,
                             @RequestParam(required = false) Tri tri,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "0") int carte,
                             Model model) {

        Filtre filtre = new Filtre(ville, prixMin, prixMax, typeBien,
                nbPiecesMin, surfaceMin, lat, lng, rayon,
                tri == null ? Tri.PRIX_ASC : tri);

        List<BienImmobilier> tous = recherche.rechercher(filtre);
        List<BienImmobilier> pageCourante = recherche.page(tous, page);

        model.addAttribute("resultats", pageCourante);
        model.addAttribute("tousResultats", tous);          // pour la carte
        model.addAttribute("totalResultats", tous.size());
        model.addAttribute("totalPages", recherche.nombreDePages(tous.size()));
        model.addAttribute("page", page);
        model.addAttribute("vueCarte", carte == 1);
        model.addAttribute("carte", carte == 1);            // pour la pagination

        // Points legers pour la carte (jamais l'entite complete en JS)
        model.addAttribute("pointsCarte", tous.stream()
                .filter(b -> b.getLatitude() != null && b.getLongitude() != null)
                .map(b -> new PointCarte(b.getId(), b.getTitre(),
                        b.getPrix() == null ? 0 : b.getPrix().doubleValue(),
                        b.getSurface() == null ? 0 : b.getSurface(),
                        b.getLatitude(), b.getLongitude()))
                .toList());

        // criteres (reaffichage du formulaire)
        model.addAttribute("ville", ville);
        model.addAttribute("prixMin", prixMin);
        model.addAttribute("prixMax", prixMax);
        model.addAttribute("typeBien", typeBien);
        model.addAttribute("nbPiecesMin", nbPiecesMin);
        model.addAttribute("surfaceMin", surfaceMin);
        model.addAttribute("lat", lat);
        model.addAttribute("lng", lng);
        model.addAttribute("rayon", rayon);
        model.addAttribute("tri", tri);
        model.addAttribute("types", TypeBien.values());
        model.addAttribute("tris", Tri.values());
        return "recherche";
    }

    /** Enregistre la recherche courante = alerte e-mail automatique. */    @PostMapping("/recherches/enregistrer")
    public String enregistrer(@RequestParam(required = false) String ville,
                              @RequestParam(required = false) BigDecimal prixMin,
                              @RequestParam(required = false) BigDecimal prixMax,
                              @RequestParam(required = false) TypeBien typeBien,
                              @RequestParam(required = false) Integer nbPiecesMin,
                              @RequestParam(required = false) Integer surfaceMin,
                              @RequestParam(required = false) Double lat,
                              @RequestParam(required = false) Double lng,
                              @RequestParam(required = false) Integer rayon,
                              @RequestParam(required = false) String nom,
                              RedirectAttributes flash) {
        Utilisateur moi = connecte();
        if (moi == null) return "redirect:/login";

        RechercheEnregistree r = new RechercheEnregistree();
        r.setUtilisateur(moi);
        r.setVille(ville);
        r.setPrixMin(prixMin);
        r.setPrixMax(prixMax);
        r.setTypeBien(typeBien);
        r.setNbPiecesMin(nbPiecesMin);
        r.setSurfaceMin(surfaceMin);
        r.setLatitude(lat);
        r.setLongitude(lng);
        r.setRayonKm(rayon);
        r.setNom(nom != null && !nom.isBlank() ? nom.trim()
                : construireNom(ville, prixMax, typeBien));
        recherches.save(r);

        flash.addFlashAttribute("succes",
                "🔔 Alerte creee : vous recevrez un e-mail a chaque nouvelle annonce correspondante.");
        return "redirect:/mes-recherches";
    }

    /** Mes recherches enregistrees (alertes). */
    @GetMapping("/mes-recherches")
    public String mesRecherches(Model model) {
        Utilisateur moi = connecte();
        if (moi == null) return "redirect:/login";
        model.addAttribute("alertes",
                recherches.findByUtilisateurIdOrderByDateCreationDesc(moi.getId()));
        return "mes-recherches";
    }

    @PostMapping("/recherches/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        Utilisateur moi = connecte();
        recherches.findById(id).ifPresent(r -> {
            if (r.getUtilisateur().getId().equals(moi.getId())) {
                recherches.delete(r);
            }
        });
        flash.addFlashAttribute("succes", "Alerte supprimee.");
        return "redirect:/mes-recherches";
    }

    private String construireNom(String ville, BigDecimal prixMax, TypeBien type) {
        StringBuilder sb = new StringBuilder();
        sb.append(type != null ? type : "Tous biens");
        if (ville != null && !ville.isBlank()) sb.append(" a ").append(ville.trim());
        if (prixMax != null) sb.append(" < ").append(prixMax).append(" DT");
        return sb.toString();
    }

    private Utilisateur connecte() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        return utilisateurs.findByEmail(auth.getName()).orElse(null);
    }

    /** Point leger affiche sur la carte des resultats. */
    public record PointCarte(Long id, String titre, double prix, double surface,
                             Double latitude, Double longitude) {
    }
}
