package com.agence.service;

import com.agence.model.BienImmobilier;
import com.agence.model.enumeration.StatutBien;
import com.agence.model.enumeration.TypeBien;
import com.agence.repository.BienImmobilierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Moteur d'analyse « les grands portails » — les fonctions qui rendent
 * le site unique :
 *
 * <ul>
 *   <li><b>Radar de prix</b> : prix au m² du bien vs prix moyen de la
 *       ville → « Bonne affaire : -18 % sous le marché » ;</li>
 *   <li><b>Score d'exactitude</b> (0-100) : ce qui a été vérifié dans
 *       l'annonce (photos, position, description, cohérence du prix,
 *       contact, validation admin) ;</li>
 *   <li><b>Estimation en ligne</b> : valeur estimée d'un bien selon le
 *       marché réel des annonces de la ville ;</li>
 *   <li><b>Verdict du comparateur</b> : quelle annonce est la meilleure
 *       affaire (rapport surface/prix + marché + fiabilité).</li>
 * </ul>
 */
@Service
public class AnalyseService {

    private final BienImmobilierRepository biens;

    public AnalyseService(BienImmobilierRepository biens) {
        this.biens = biens;
    }

    // ============================================================
    //  1. RADAR DE PRIX — le bien est-il une bonne affaire ?
    // ============================================================

    /** Resultat du radar de prix pour une annonce. */
    public record RadarPrix(double prixM2, double moyenneVille, int ecartPct, String verdict) {
        public boolean estBonneAffaire() { return ecartPct <= -10; }
        public boolean estSurpeuple() { return ecartPct >= 10; }
    }

    /** Prix moyen au m² des annonces DISPONIBLES d'une ville. */
    public double prixMoyenM2(String ville) {
        if (ville == null || ville.isBlank()) return 0;
        List<BienImmobilier> deLaVille = biens.rechercher(ville, null, null, null, null);
        return moyenneM2(deLaVille);
    }

    /** Moyenne des prix/m² (0 si aucune reference). */
    public double moyenneM2(List<BienImmobilier> liste) {
        double total = 0;
        int n = 0;
        for (BienImmobilier b : liste) {
            double pm2 = b.prixParM2();
            if (pm2 > 0) {
                total += pm2;
                n++;
            }
        }
        return n == 0 ? 0 : total / n;
    }

    /** Radar complet pour une annonce. */
    @Transactional(readOnly = true)
    public RadarPrix radar(BienImmobilier bien) {
        double prixM2 = bien.prixParM2();
        double moyenne = prixMoyenM2(bien.getAdresse().getVille());

        if (prixM2 <= 0 || moyenne <= 0) {
            return new RadarPrix(prixM2, 0, 0,
                    "Pas assez d'annonces comparables dans cette ville pour calculer le marché.");
        }
        int ecart = (int) Math.round(((prixM2 - moyenne) / moyenne) * 100);
        String verdict;
        if (ecart <= -10) {
            verdict = "💰 BONNE AFFAIRE : " + Math.abs(ecart)
                    + " % sous le prix moyen de la ville !";
        } else if (ecart >= 10) {
            verdict = "⚠ " + ecart + " % au-dessus du prix moyen de la ville.";
        } else {
            verdict = "✅ Prix aligné sur le marché (écart " + ecart + " %).";
        }
        return new RadarPrix(prixM2, moyenne, ecart, verdict);
    }

    // ============================================================
    //  2. SCORE D'EXACTITUDE — ce qui a été vérifié dans l'annonce
    // ============================================================

    /** Un critere d'exactitude : libellé + valeur obtenue (0-max). */
    public record Critere(String libelle, int points, int obtenus) {
        public boolean estSatisfait() { return obtenus >= points; }
    }

    public record ScoreExactitude(int score, List<Critere> criteres) {
        public String niveau() {
            if (score >= 80) return "TRÈS FIABLE";
            if (score >= 55) return "FIABLE";
            if (score >= 35) return "À VÉRIFIER";
            return "PEU FIABLE";
        }
    }

    /** Calcul du score d'exactitude (0 a 100) + detail des criteres. */
    @Transactional(readOnly = true)
    public ScoreExactitude exactitude(BienImmobilier bien) {
        List<Critere> criteres = new ArrayList<>();

        int photos = bien.getPhotos() == null ? 0 : bien.getPhotos().size();
        criteres.add(new Critere("Au moins 3 photos réelles", 25,
                photos >= 3 ? 25 : photos > 0 ? 10 : 0));

        criteres.add(new Critere("Position exacte sur la carte", 20,
                bien.aLocalisation() ? 20 : 0));

        String desc = bien.getDescription() == null ? "" : bien.getDescription();
        criteres.add(new Critere("Description détaillée (100 caractères +)", 15,
                desc.length() >= 100 ? 15 : desc.length() >= 40 ? 8 : 0));

        RadarPrix radar = radar(bien);
        int coherence = 15;
        if (radar.moyenneVille() > 0 && Math.abs(radar.ecartPct()) > 40) {
            coherence = 0; // prix incoherent avec le marche = drapeau rouge
        } else if (radar.moyenneVille() > 0 && Math.abs(radar.ecartPct()) > 25) {
            coherence = 8;
        }
        criteres.add(new Critere("Prix cohérent avec le marché de la ville", 15, coherence));

        boolean contact = bien.getTelephone() != null && !bien.getTelephone().isBlank();
        boolean whatsapp = bien.getWhatsapp() != null && !bien.getWhatsapp().isBlank();
        criteres.add(new Critere("Téléphone + WhatsApp du vendeur", 10,
                contact && whatsapp ? 10 : contact ? 6 : 0));

        criteres.add(new Critere("Annonce vérifiée par l'administrateur", 15,
                bien.isVerifiee() ? 15 : 0));

        int total = criteres.stream().mapToInt(Critere::obtenus).sum();
        return new ScoreExactitude(total, criteres);
    }

    // ============================================================
    //  3. ESTIMATION EN LIGNE — combien vaut ce bien ?
    // ============================================================

    public record Estimation(BigDecimal bas, BigDecimal moyen, BigDecimal haut,
                             double prixM2Ref, String commentaire) {
    }

    /**
     * Estimation fondee sur le marche REEL : prix/m² moyen de la ville
     * (ou du pays a defaut) applique a la surface, avec une fourchette
     * de +/- 12 % selon le type de bien.
     */
    @Transactional(readOnly = true)
    public Estimation estimer(TypeBien type, double surface, String ville) {
        if (surface <= 0) {
            throw new IllegalArgumentException("La surface doit etre positive.");
        }
        double ref = prixMoyenM2(ville);
        String commentaire;
        if (ref <= 0) {
            ref = moyenneM2(biens.rechercher(null, null, null, null, null));
            commentaire = "Reference nationale (peu d'annonces dans cette ville).";
        } else {
            commentaire = "Basé sur les annonces en ligne de "
                    + (ville == null || ville.isBlank() ? "la ville" : ville) + ".";
        }
        if (ref <= 0) {
            throw new IllegalStateException("Aucune annonce pour calibrer l'estimation.");
        }

        // Ajustement par type : villa > maison > appartement > studio
        double coefficient = switch (type == null ? TypeBien.APPARTEMENT : type) {
            case VILLA -> 1.15;
            case MAISON -> 1.05;
            case APPARTEMENT -> 1.0;
            case STUDIO -> 0.95;
            case TERRAIN -> 0.7;
            case LOCAL_COMMERCIAL -> 1.2;
        };
        double base = ref * coefficient * surface;

        return new Arrondi(base).calculer(commentaire);
    }

    /** Petit helper pour arrondir proprement l'estimation. */
    private record Arrondi(double base) {
        Estimation calculer(String commentaire) {
            BigDecimal moyen = BigDecimal.valueOf(base).setScale(0, RoundingMode.HALF_UP);
            BigDecimal bas = moyen.multiply(BigDecimal.valueOf(0.88)).setScale(0, RoundingMode.HALF_UP);
            BigDecimal haut = moyen.multiply(BigDecimal.valueOf(1.12)).setScale(0, RoundingMode.HALF_UP);
            return new Estimation(bas, moyen, haut, base, commentaire);
        }
    }

    // ============================================================
    //  4. COMPARATEUR — quelle est la meilleure affaire ?
    // ============================================================

    /** Note globale d'une annonce /100 (utilisee par le comparateur). */
    @Transactional(readOnly = true)
    public int noteBien(BienImmobilier bien, double meilleurPm2, double moyenneM2) {
        double pm2 = bien.prixParM2();

        // 1) Rapport surface/prix : le moins cher au m² du lot = 40 pts
        int rapport = 0;
        if (pm2 > 0 && meilleurPm2 > 0) {
            rapport = (int) Math.round(40 * (pm2 / meilleurPm2));
        }

        // 2) Coherence marche : 30 pts (ecart <= 0 = 30, au-dela decroit)
        int marche = 15;
        if (moyenneM2 > 0 && pm2 > 0) {
            double ecart = (pm2 - moyenneM2) / moyenneM2; // -1..+1
            marche = (int) Math.round(30 * Math.max(0, 1 - Math.max(ecart, 0)));
        }

        // 3) Fiabilite : score d'exactitude ramene sur 30 pts
        int fiabilite = (int) Math.round(30 * exactitude(bien).score() / 100.0);

        return Math.min(100, rapport + marche + fiabilite);
    }

    /** Verdict du comparateur : l'annonce la mieux notee. */
    @Transactional(readOnly = true)
    public String verdictComparateur(List<BienImmobilier> selection) {
        if (selection.isEmpty()) return "Aucune annonce a comparer.";
        double meilleurPm2 = selection.stream()
                .mapToDouble(BienImmobilier::prixParM2).filter(x -> x > 0)
                .min().orElse(0);
        double moyenne = moyenneM2(selection);

        BienImmobilier gagnant = selection.stream()
                .max(Comparator.comparingInt(b -> noteBien(b, meilleurPm2, moyenne)))
                .orElse(selection.get(0));

        int note = noteBien(gagnant, meilleurPm2, moyenne);
        return "🏆 Meilleure affaire du lot : « " + gagnant.getTitre()
                + " » — note " + note + "/100 ("
                + Math.round(gagnant.prixParM2()) + " DT/m²).";
    }
}
