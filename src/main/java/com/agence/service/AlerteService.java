package com.agence.service;

import com.agence.model.BienImmobilier;
import com.agence.model.RechercheEnregistree;
import com.agence.notification.NotificationService;
import com.agence.repository.RechercheEnregistreeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * ALERTES E-MAIL automatiques : a chaque publication d'une annonce,
 * toutes les recherches enregistrees des utilisateurs sont testees ;
 * celles qui correspondent declenchent un e-mail (« 1 nouvelle annonce
 * correspond a votre alerte »).
 */
@Service
public class AlerteService {

    private final RechercheEnregistreeRepository recherches;
    private final NotificationService notification;

    public AlerteService(RechercheEnregistreeRepository recherches,
                         NotificationService notification) {
        this.recherches = recherches;
        this.notification = notification;
    }

    /** Teste une annonce contre toutes les alertes et previent les interesses. */
    @Transactional
    public int verifierNouvelleAnnonce(BienImmobilier bien) {
        if (bien == null || !bien.estDisponible()) return 0;

        int envoyees = 0;
        for (RechercheEnregistree alerte : recherches.findAllByOrderByDateCreationDesc()) {
            if (correspond(bien, alerte)) {
                notification.envoyer(
                        alerte.getUtilisateur().getEmail(),
                        "🔔 Nouvelle annonce qui vous correspond : " + bien.getTitre(),
                        "Votre alerte « " + alerte.getNom() + " » vient de matcher : "
                                + bien.getTitre() + " — "
                                + bien.getPrix() + " DT, "
                                + bien.getAdresse().getVille()
                                + ". Consultez-la : /biens/" + bien.getId());
                alerte.setNbAlertes(alerte.getNbAlertes() + 1);
                alerte.setDerniereAlerte(LocalDateTime.now());
                recherches.save(alerte);
                envoyees++;
            }
        }
        return envoyees;
    }

    /** Une annonce correspond-elle aux criteres d'une alerte ? */
    public boolean correspond(BienImmobilier bien, RechercheEnregistree a) {
        if (a.getVille() != null && !a.getVille().isBlank()) {
            if (bien.getAdresse().getVille() == null
                    || !bien.getAdresse().getVille().toLowerCase()
                           .contains(a.getVille().toLowerCase())) {
                return false;
            }
        }
        if (a.getPrixMin() != null
                && bien.getPrix().compareTo(a.getPrixMin()) < 0) return false;
        if (a.getPrixMax() != null
                && bien.getPrix().compareTo(a.getPrixMax()) > 0) return false;
        if (a.getTypeBien() != null && bien.getTypeBien() != a.getTypeBien()) return false;
        if (a.getNbPiecesMin() != null && bien.getNbPieces() < a.getNbPiecesMin()) return false;
        if (a.getSurfaceMin() != null
                && (bien.getSurface() == null || bien.getSurface() < a.getSurfaceMin())) {
            return false;
        }
        // Critere geographique : le bien doit tomber dans le rayon
        if (a.getLatitude() != null && a.getLongitude() != null) {
            Double d = RechercheService.distanceKm(a.getLatitude(), a.getLongitude(),
                    bien.getLatitude(), bien.getLongitude());
            if (d == null) return false; // annonce sans position = hors alerte geo
            double rayon = a.getRayonKm() != null ? a.getRayonKm() : 20;
            if (d > rayon) return false;
        }
        return true;
    }
}
