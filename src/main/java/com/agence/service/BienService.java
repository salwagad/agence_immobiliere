package com.agence.service;

import com.agence.model.BienImmobilier;
import com.agence.model.HistoriquePrix;
import com.agence.model.Utilisateur;
import com.agence.model.enumeration.Role;
import com.agence.model.enumeration.StatutBien;
import com.agence.repository.BienImmobilierRepository;
import com.agence.repository.HistoriquePrixRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service métier des annonces — LOGIQUE SANS INTERMEDIAIRE.
 *
 * <ul>
 *   <li>le PROPRIETAIRE publie et gere lui-meme ses annonces ;</li>
 *   <li>chaque publication declenche les ALERTES E-MAIL des
 *       recherches enregistrees correspondantes ;</li>
 *   <li>toute evolution de prix est enregistree dans l'HISTORIQUE
 *       (courbe + badge « prix en baisse ») ;</li>
 *   <li>compteur de VUES pour les statistiques du proprietaire.</li>
 * </ul>
 */
@Service
public class BienService {

    private final BienImmobilierRepository biens;
    private final HistoriquePrixRepository historique;
    private final AlerteService alertes;

    public BienService(BienImmobilierRepository biens,
                       HistoriquePrixRepository historique,
                       AlerteService alertes) {
        this.biens = biens;
        this.historique = historique;
        this.alertes = alertes;
    }

    /** Publication d'une annonce par le proprietaire connecte. */
    @Transactional
    public BienImmobilier creer(BienImmobilier bien, Utilisateur proprietaire) {
        if (proprietaire.getRole() != Role.PROPRIETAIRE
                && proprietaire.getRole() != Role.ADMIN) {
            throw new IllegalStateException(
                    "Seul un proprietaire peut publier une annonce.");
        }
        bien.setProprietaire(proprietaire);
        if (bien.getStatut() == null) {
            bien.setStatut(StatutBien.DISPONIBLE);
        }
        BienImmobilier enregistre = biens.save(bien);

        // Historique du prix des la publication (courbe d'evolution)
        historique.save(new HistoriquePrix(enregistre, enregistre.getPrix()));

        // Alertes e-mail : les recherches enregistrees qui matchent
        alertes.verifierNouvelleAnnonce(enregistre);

        return enregistre;
    }

    /**
     * Modification — reservee au proprietaire de l'annonce (ou ADMIN).
     * Les donnees sensibles (vues, verification, photos existantes,
     * position) sont preservees ; un changement de prix complete
     * l'historique.
     */
    @Transactional
    public BienImmobilier modifier(BienImmobilier bien, Utilisateur acteur) {
        BienImmobilier existant = charger(bien.getId());
        verifierProprietaire(existant, acteur);

        bien.setProprietaire(existant.getProprietaire());
        bien.setStatut(existant.getStatut());
        bien.setVues(existant.getVues());
        bien.setVerifiee(existant.isVerifiee());
        bien.setCoupDeCoeur(existant.isCoupDeCoeur());
        if (bien.getPhotos() == null || bien.getPhotos().isEmpty()) {
            bien.setPhotos(existant.getPhotos());
        }
        if (bien.getLatitude() == null || bien.getLongitude() == null) {
            bien.setLatitude(existant.getLatitude());
            bien.setLongitude(existant.getLongitude());
        }
        if (bien.getEquipements() == null || bien.getEquipements().isEmpty()) {
            bien.setEquipements(existant.getEquipements());
        }

        BienImmobilier maj = biens.save(bien);

        // Prix modifie -> entree d'historique (badge « prix en baisse »)
        if (existant.getPrix() != null && maj.getPrix() != null
                && existant.getPrix().compareTo(maj.getPrix()) != 0) {
            historique.save(new HistoriquePrix(maj, maj.getPrix()));
            if (maj.estDisponible()) {
                alertes.verifierNouvelleAnnonce(maj); // le prix baisse = alerte
            }
        }
        return maj;
    }

    /**
     * Changement de statut par le proprietaire :
     * DISPONIBLE <-> LOUE / VENDU / ARCHIVE.
     */
    @Transactional
    public void changerStatut(Long bienId, StatutBien nouveauStatut, Utilisateur acteur) {
        BienImmobilier bien = charger(bienId);
        verifierProprietaire(bien, acteur);
        bien.setStatut(nouveauStatut);
        biens.save(bien);
    }

    /** Consultation d'une fiche. */
    public BienImmobilier charger(Long bienId) {
        return biens.findById(bienId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Annonce introuvable : " + bienId));
    }

    /** Compteur de vues : appele a chaque ouverture de fiche. */
    @Transactional
    public void incrementerVue(Long bienId) {
        biens.findById(bienId).ifPresent(b -> {
            b.incrementerVue();
            biens.save(b);
        });
    }

    /** Coup de coeur du proprietaire (badge vedette sur le site). */
    @Transactional
    public void basculerCoupDeCoeur(Long bienId, Utilisateur acteur) {
        BienImmobilier bien = charger(bienId);
        verifierProprietaire(bien, acteur);
        bien.setCoupDeCoeur(!bien.isCoupDeCoeur());
        biens.save(bien);
    }

    /** Historique complet des prix d'une annonce (courbe). */
    public List<HistoriquePrix> historiquePrix(Long bienId) {
        return historique.findByBienIdOrderByDateAsc(bienId);
    }

    /** Vrai si le prix actuel est inferieur au plus haut prix historique. */
    public boolean prixEnBaisse(Long bienId) {
        List<HistoriquePrix> entrees = historiquePrix(bienId);
        if (entrees.size() < 2) return false;
        double maxAvant = entrees.subList(0, entrees.size() - 1).stream()
                .mapToDouble(h -> h.getPrix().doubleValue()).max().orElse(0);
        double actuel = entrees.get(entrees.size() - 1).getPrix().doubleValue();
        return actuel < maxAvant;
    }

    /** Annonces d'un proprietaire (son espace personnel). */
    public List<BienImmobilier> annoncesDuProprietaire(Long proprietaireId) {
        return biens.findByProprietaireIdOrderByDateCreationDesc(proprietaireId);
    }

    /** Seul le proprietaire de l'annonce (ou l'ADMIN) peut la gerer. */
    private void verifierProprietaire(BienImmobilier bien, Utilisateur acteur) {
        boolean proprietaireDeLAnnonce = bien.getProprietaire() != null
                && bien.getProprietaire().getId().equals(acteur.getId());
        if (!proprietaireDeLAnnonce && acteur.getRole() != Role.ADMIN) {
            throw new IllegalStateException(
                    "Vous ne pouvez gerer que vos propres annonces.");
        }
    }
}
