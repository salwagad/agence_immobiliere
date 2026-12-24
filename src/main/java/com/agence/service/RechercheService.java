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
 * Moteur de recherche AVANCEE.
 *
 * <p>Critères : localisation (ville), fourchette de budget, type,
 * nombre de pièces, surface minimum, et <b>distance par rapport à un
 * point bien determiné</b> (« les biens disponibles les plus proches
 * de… » avec rayon en km).</p>
 *
 * <p>Tris disponibles : prix croissant/décroissant, surface,
 * prix/m², les plus récents, et <b>les plus proches</b> (geo-tri).</p>
 *
 * <p>Seuls les biens DISPONIBLES sont retournés.</p>
 */
@Service
public class RechercheService {

    /** Nombre de resultats par page. */
    public static final int TAILLE_PAGE = 10;

    /** Tris proposes a l'utilisateur. */
    public enum Tri {
        PRIX_ASC("Prix croissant"),
        PRIX_DESC("Prix décroissant"),
        SURFACE_DESC("Surface décroissante"),
        PM2_ASC("Prix au m² (le moins cher)"),
        RECENT("Les plus récents"),
        DISTANCE("Les plus proches du point choisi");

        public final String libelle;
        Tri(String libelle) { this.libelle = libelle; }
    }

    /** Filtre complet d'une recherche avancee (tous les champs optionnels). */
    public record Filtre(String ville, BigDecimal prixMin, BigDecimal prixMax,
                         TypeBien typeBien, Integer nbPiecesMin, Integer surfaceMin,
                         Double latitude, Double longitude, Integer rayonKm,
                         Tri tri) {

        public static Filtre simple(String ville, BigDecimal prixMin, BigDecimal prixMax,
                                    TypeBien typeBien, Integer pieces) {
            return new Filtre(ville, prixMin, prixMax, typeBien, pieces, null,
                    null, null, null, Tri.PRIX_ASC);
        }
    }

    private final BienImmobilierRepository biens;

    public RechercheService(BienImmobilierRepository biens) {
        this.biens = biens;
    }

    /** Recherche complete avec tous les criteres (un critere nul = non filtre). */
    @Transactional(readOnly = true)
    public List<BienImmobilier> rechercher(Filtre f) {
        String villeTrim = (f.ville() == null || f.ville().isBlank()) ? null : f.ville().trim();

        List<BienImmobilier> resultats = new ArrayList<>(
                biens.rechercher(villeTrim, f.prixMin(), f.prixMax(), f.typeBien(), f.nbPiecesMin()));

        // Surface minimum (filtre applicque en memoire)
        if (f.surfaceMin() != null) {
            resultats.removeIf(b -> b.getSurface() == null
                    || b.getSurface() < f.surfaceMin());
        }

        // Distance : « les biens les plus proches d'un point » (rayon km)
        boolean geoActif = f.latitude() != null && f.longitude() != null;
        if (geoActif) {
            for (BienImmobilier b : resultats) {
                b.setNoteDistance(distanceKm(f.latitude(), f.longitude(),
                        b.getLatitude(), b.getLongitude()));
            }
            double rayon = f.rayonKm() != null ? f.rayonKm() : 50;
            resultats.removeIf(b -> b.getNoteDistance() == null
                    || b.getNoteDistance() > rayon);
        }

        trier(resultats, geoActif && f.tri() == Tri.DISTANCE ? Tri.DISTANCE
                : (f.tri() == null ? Tri.PRIX_ASC : f.tri()));
        return resultats;
    }

    /** Recherche simple (compatibilite avec les appels existants). */
    public List<BienImmobilier> rechercher(String ville, BigDecimal prixMin, BigDecimal prixMax,
                                           TypeBien typeBien, Integer nbPiecesMin) {
        return rechercher(Filtre.simple(ville, prixMin, prixMax, typeBien, nbPiecesMin));
    }

    /** Decoupage en pages de 10. */
    public List<BienImmobilier> page(List<BienImmobilier> tous, int numeroPage) {
        int debut = Math.max(0, numeroPage * TAILLE_PAGE);
        if (debut >= tous.size()) return List.of();
        return tous.subList(debut, Math.min(debut + TAILLE_PAGE, tous.size()));
    }

    public int nombreDePages(int totalResultats) {
        return (int) Math.ceil((double) totalResultats / TAILLE_PAGE);
    }

    /** Application d'un tri a la liste. */
    public void trier(List<BienImmobilier> liste, Tri tri) {
        Comparator<BienImmobilier> cmp = switch (tri == null ? Tri.PRIX_ASC : tri) {
            case PRIX_ASC -> Comparator.comparing(BienImmobilier::getPrix);
            case PRIX_DESC -> Comparator.comparing(BienImmobilier::getPrix).reversed();
            case SURFACE_DESC -> Comparator.comparing(BienImmobilier::getSurface,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case PM2_ASC -> Comparator.comparingDouble(BienImmobilier::prixParM2)
                    .thenComparing(BienImmobilier::getPrix);
            case RECENT -> Comparator.comparing(BienImmobilier::getDateCreation).reversed();
            case DISTANCE -> Comparator.comparing(BienImmobilier::getNoteDistance,
                    Comparator.nullsLast(Comparator.naturalOrder()));
        };
        liste.sort(cmp);
    }

    /** Distance en kilometres entre deux points GPS (haversine). */
    public static Double distanceKm(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) return null;
        double r = 6371; // rayon de la Terre
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Math.round(r * c * 10.0) / 10.0; // 0,1 km
    }
}
