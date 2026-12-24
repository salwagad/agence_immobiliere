package com.agence.service;

import com.agence.model.BienImmobilier;
import com.agence.model.enumeration.TypeBien;
import com.agence.repository.BienImmobilierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * ASSISTANT DE CHOIX — aide le client a trouver LE bon bien.
 *
 * <p>Trois questions (budget, ville, profil) et le site classe les
 * annonces DISPONIBLES par « note de pertinence » /100 avec les
 * RAISONS qui justifient chaque recommandation :</p>
 *
 * <ul>
 *   <li>le bien tient dans le budget (jusqu'a 40 pts) ;</li>
 *   <li>il correspond au profil (famille / etudiant / couple /
 *       investisseur) via surface, pieces et equipements (30 pts) ;</li>
 *   <li>il est une bonne affaire vs le marche de la ville (20 pts) ;</li>
 *   <li>il est fiable (score d'exactitude) (10 pts).</li>
 * </ul>
 */
@Service
public class AssistantService {

    public enum Profil {
        FAMILLE("👨‍👩‍👧 Famille — besoin de pieces et d'espace",
                List.of(TypeBien.MAISON, TypeBien.APPARTEMENT, TypeBien.VILLA)),
        ETUDIANT("🎓 Étudiant — budget serré, proche du centre",
                List.of(TypeBien.STUDIO, TypeBien.APPARTEMENT)),
        COUPLE("💑 Jeune couple — cosy et abordable",
                List.of(TypeBien.APPARTEMENT, TypeBien.MAISON, TypeBien.STUDIO)),
        INVESTISSEUR("📈 Investisseur — meilleur prix au m²",
                List.of(TypeBien.APPARTEMENT, TypeBien.STUDIO,
                        TypeBien.LOCAL_COMMERCIAL, TypeBien.TERRAIN));

        public final String libelle;
        public final List<TypeBien> typesPref;
        Profil(String libelle, List<TypeBien> typesPref) {
            this.libelle = libelle;
            this.typesPref = typesPref;
        }
    }

    /** Une recommandation : l'annonce + sa note + les raisons. */
    public record Recommandation(BienImmobilier bien, int note, List<String> raisons) {}

    private final BienImmobilierRepository biens;
    private final AnalyseService analyse;

    public AssistantService(BienImmobilierRepository biens, AnalyseService analyse) {
        this.biens = biens;
        this.analyse = analyse;
    }

    /** Top N annonces qui repondent au besoin de l'utilisateur. */
    @Transactional(readOnly = true)
    public List<Recommandation> recommander(BigDecimal budgetMax, String ville,
                                            Profil profil, int topN) {
        List<BienImmobilier> candidats = biens.rechercher(
                (ville == null || ville.isBlank()) ? null : ville.trim(),
                null, budgetMax, null, null);

        double moyenneMarche = analyse.moyenneM2(candidats);

        List<Recommandation> recommandations = new ArrayList<>();
        for (BienImmobilier b : candidats) {
            int note = 0;
            List<String> raisons = new ArrayList<>();

            // 1. Budget (40 pts)
            if (budgetMax != null && b.getPrix().compareTo(budgetMax) <= 0) {
                int marge = (int) ((budgetMax.doubleValue() - b.getPrix().doubleValue())
                        / budgetMax.doubleValue() * 100);
                note += 40;
                raisons.add(marge >= 15
                        ? "💰 " + marge + " % sous votre budget"
                        : "💰 Rentre dans votre budget");
            } else {
                note += 10;
                raisons.add("⚠ Légèrement au-dessus de votre budget");
            }

            // 2. Profil (30 pts)
            note += pointsProfil(b, profil, raisons);

            // 3. Marche (20 pts) : moins cher au m² = meilleure affaire
            double pm2 = b.prixParM2();
            if (moyenneMarche > 0 && pm2 > 0) {
                double ecart = (pm2 - moyenneMarche) / moyenneMarche;
                int pts = (int) Math.round(20 * Math.max(0, 1 - Math.max(ecart, -1)));
                note += pts;
                if (ecart <= -0.05) {
                    raisons.add("📉 " + Math.abs(Math.round(ecart * 100))
                            + " % sous le prix moyen de la ville");
                }
            }

            // 4. Fiabilite (10 pts)
            int fiab = analyse.exactitude(b).score();
            note += fiab / 10;
            if (fiab >= 80) raisons.add("✅ Annonce très fiable (" + fiab + "/100)");

            recommandations.add(new Recommandation(b, Math.min(100, note), raisons));
        }

        recommandations.sort(Comparator.comparingInt(Recommandation::note).reversed());
        return recommandations.size() > topN
                ? recommandations.subList(0, topN) : recommandations;
    }

    /** Points gagnes selon le profil de l'utilisateur. */
    private int pointsProfil(BienImmobilier b, Profil profil, List<String> raisons) {
        if (profil == null) return 15;
        int pts = 0;

        if (profil.typesPref.contains(b.getTypeBien())) {
            pts += 12;
        }
        int pieces = b.getNbPieces();
        double surface = b.getSurface() == null ? 0 : b.getSurface();

        pts += switch (profil) {
            case FAMILLE -> {
                if (pieces >= 4) {
                    raisonsOk(raisons, "🏠 " + pieces + " pièces : idéal pour une famille");
                    yield 18;
                }
                if (pieces == 3) yield 12;
                yield 3;
            }
            case ETUDIANT -> {
                if (pieces <= 1 || surface <= 40) {
                    raisonsOk(raisons, "🎒 Compact et abordable : parfait pour un étudiant");
                    yield 18;
                }
                yield 6;
            }
            case COUPLE -> {
                if (pieces == 2 || pieces == 3) {
                    raisonsOk(raisons, "💑 2-3 pièces : le bon format pour un couple");
                    yield 18;
                }
                yield 8;
            }
            case INVESTISSEUR -> {
                double pm2 = b.prixParM2();
                if (pm2 > 0 && pm2 <= 1500) {
                    raisonsOk(raisons, "📈 Bon prix au m² : rendement potentiel");
                    yield 18;
                }
                yield 8;
            }
        };
        return pts;
    }

    /** Ajoute une raison (helper pour eviter les doublons). */
    private void raisonsOk(List<String> raisons, String raison) {
        raisons.add(raison);
    }
}
