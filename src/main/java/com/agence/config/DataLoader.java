package com.agence.config;

import com.agence.model.*;
import com.agence.model.enumeration.MotifSignalement;
import com.agence.model.enumeration.Role;
import com.agence.model.enumeration.StatutBien;
import com.agence.model.enumeration.StatutSignalement;
import com.agence.model.enumeration.TypeBien;
import com.agence.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Jeu de donnees de demonstration — LOGIQUE SANS INTERMEDIAIRE :
 * un ADMIN (patron du site), deux PROPRIETAIRES qui publient eux-memes
 * leurs annonces avancees (photos, position GPS, equipements), un
 * CLIENT qui cherche et contacte directement le vendeur, plus des
 * messages (avec photo jointe), un signalement, un favori et une
 * alerte e-mail.
 *
 * <p>Charge uniquement si la base est vide.</p>
 */
@Component
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final UtilisateurRepository utilisateurs;
    private final BienImmobilierRepository biens;
    private final MessageRepository messages;
    private final HistoriquePrixRepository historique;
    private final SignalementRepository signalements;
    private final FavoriRepository favoris;
    private final RechercheEnregistreeRepository recherches;
    private final PasswordEncoder encoder;

    public DataLoader(UtilisateurRepository utilisateurs,
                      BienImmobilierRepository biens,
                      MessageRepository messages,
                      HistoriquePrixRepository historique,
                      SignalementRepository signalements,
                      FavoriRepository favoris,
                      RechercheEnregistreeRepository recherches,
                      PasswordEncoder encoder) {
        this.utilisateurs = utilisateurs;
        this.biens = biens;
        this.messages = messages;
        this.historique = historique;
        this.signalements = signalements;
        this.favoris = favoris;
        this.recherches = recherches;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (utilisateurs.count() > 0) {
            return; // la base contient deja des donnees
        }

        // --- Comptes ---
        Utilisateur admin = utilisateurs.save(new Utilisateur(
                "Admin Agence", "admin@agence.tn",
                encoder.encode("admin123"), Role.ADMIN));

        Utilisateur hédi = utilisateurs.save(new Utilisateur(
                "Hédi Ben Salah", "proprietaire@agence.tn",
                encoder.encode("proprio123"), Role.PROPRIETAIRE));

        Utilisateur amine = utilisateurs.save(new Utilisateur(
                "Amine Trabelsi", "proprietaire2@agence.tn",
                encoder.encode("proprio123"), Role.PROPRIETAIRE));

        Utilisateur client = utilisateurs.save(new Utilisateur(
                "Mohamed Gharbi", "client@agence.tn",
                encoder.encode("client123"), Role.CLIENT));

        // --- Annonces AVANCEES publiees par les proprietaires eux-memes ---
        // (photos, position GPS exacte, equipements, caracteristiques precises)

        BienImmobilier maisonNabeul = publier(hédi, "Maison familiale a Nabeul",
                "Maison de 4 chambres avec grand jardin arrose, proche de la plage "
                        + "et des ecoles. Cuisine equipee, double garage et terrasse "
                        + "exposee sud. Quartier calme et residentiel, toutes "
                        + "commodites a moins de 5 minutes a pied.",
                new BigDecimal("300"), 140, 4, TypeBien.MAISON,
                "12 rue de la Corniche", "8000", "Nabeul",
                "22123456", "98123456",
                36.4513, 10.7335,
                List.of("biens/demo-maison-nabeul-1.jpg", "biens/demo-maison-nabeul-2.jpg",
                        "biens/demo-maison-nabeul-3.jpg"),
                Set.of("Jardin", "Garage", "Climatisation", "Proche école", "Proche transport"),
                2, null, 2005, 42, false, true);

        BienImmobilier appartSfax = publier(hédi, "Appartement a Sfax centre",
                "Appartement lumineux au 2e etage avec ascenseur, proche du centre "
                        + "ville et de la marche. Sejour spacieux, deux chambres, "
                        + "cuisine separate et balcon avec vue sur la ville.",
                new BigDecimal("450"), 85, 3, TypeBien.APPARTEMENT,
                "Av. Habib Bourguiba", "3000", "Sfax",
                "74567890", null,
                34.7406, 10.7603,
                List.of("biens/demo-appart-tunis-1.jpg"),
                Set.of("Ascenseur", "Climatisation", "Interphone", "Proche transport"),
                1, 2, 1998, 27, false, false);

        BienImmobilier studioTunis = publier(amine, "Studio a Tunis lac",
                "Studio meuble et climatise, ideal etudiant ou jeune actif, "
                        + "au coeur du quartier des affaires du Lac 2. Immeuble "
                        + "securise avec gardien, metro et commerces a proximite "
                        + "immediate.",
                new BigDecimal("550"), 35, 1, TypeBien.STUDIO,
                "Rue du Lac", "1053", "Tunis",
                "71234567", "55112233",
                36.8444, 10.2736,
                List.of("biens/demo-appart-tunis-2.jpg"),
                Set.of("Meublé", "Climatisation", "Interphone", "Fibre optique"),
                1, 6, 2015, 18, false, false);

        BienImmobilier villaHammamet = publier(amine, "Villa a Hammamet avec piscine",
                "Superbe villa de standing avec piscine privee et vue mer, "
                        + "a 200 metres de la plage. Six pieces dont quatre "
                        + "chambres, grand salon ouvrant sur la terrasse, "
                        + "jardin paysager et garage double.",
                new BigDecimal("1200"), 220, 5, TypeBien.VILLA,
                "Route de la Corniche", "5050", "Hammamet",
                "72345678", "99887766",
                36.4000, 10.6167,
                List.of("biens/demo-villa-sousse-1.jpg", "biens/demo-villa-sousse-2.jpg"),
                Set.of("Piscine", "Jardin", "Garage", "Climatisation", "Terrasse"),
                3, null, 2012, 65, true, true);

        BienImmobilier maisonBizerte = publier(hédi, "Maison a vendre a Bizerte",
                "Maison ancienne a renoyer avec grand terrain de 600 m2, "
                        + "idiale pour un projet familial ou d'investissement. "
                        + "Quartier vivant, proximite du port et des ecoles.",
                new BigDecimal("180000"), 160, 4, TypeBien.MAISON,
                "Rue d'Algiers", "7000", "Bizerte",
                "22987654", null,
                37.2744, 9.8739,
                List.of("biens/demo-maison-bizerte-1.jpg", "biens/demo-maison-bizerte-2.jpg"),
                Set.of("Jardin", "Cave", "Proche école"),
                1, null, 1975, 12, false, false);

        BienImmobilier appartSousse = publier(amine, "Appartement vue mer a Sousse",
                "Grand appartement au 3e etage avec vue mer imprenable, a deux "
                        + "pas de la plage et de la medina. Trois chambres, "
                        + "sejour double exposition, parking privatif et "
                        + "ascenseur.",
                new BigDecimal("900"), 110, 3, TypeBien.APPARTEMENT,
                "Av. de la Liberte", "4000", "Sousse",
                "73456789", "54443322",
                35.8256, 10.6369,
                List.of("biens/demo-villa-sousse-1.jpg"),
                Set.of("Ascenseur", "Parking", "Climatisation", "Proche plage"),
                2, 3, 2010, 33, false, true);

        // --- Historique des prix : la maison de Nabeul a baisse (badge 💸) ---
        historique.save(new HistoriquePrix(maisonNabeul, new BigDecimal("320")));
        historique.save(new HistoriquePrix(maisonNabeul, maisonNabeul.getPrix()));
        historique.save(new HistoriquePrix(villaHammamet, new BigDecimal("1350")));
        historique.save(new HistoriquePrix(villaHammamet, villaHammamet.getPrix()));

        // --- Messages : le client contacte directement le proprietaire ---
        messages.save(new Message(client, hédi, maisonNabeul,
                "Bonjour, la maison de Nabeul est-elle toujours disponible ? "
                        + "Je suis interesse pour une visite samedi."));
        messages.save(new Message(hédi, client, maisonNabeul,
                "Bonjour Mohamed, oui elle est disponible. Samedi 14h vous va ?"));
        // Message avec PHOTO jointe (le client envoie une piece)
        Message avecPhoto = new Message(client, amine, villaHammamet,
                "Bonjour, voici le plan de la surface dont j'ai besoin :");
        avecPhoto.setImage("biens/demo-villa-sousse-1.jpg");
        messages.save(avecPhoto);

        // --- Favori du client (coups de coeur) ---
        favoris.save(new Favori(client, villaHammamet));

        // --- Alerte e-mail du client (recherche enregistree) ---
        RechercheEnregistree alerte = new RechercheEnregistree();
        alerte.setUtilisateur(client);
        alerte.setNom("Appartement a Tunis < 700 DT");
        alerte.setVille("Tunis");
        alerte.setPrixMax(new BigDecimal("700"));
        alerte.setTypeBien(TypeBien.APPARTEMENT);
        recherches.save(alerte);

        // --- Signalement : le client signale une annonce suspecte ---
        signalements.save(new Signalement(studioTunis, client,
                MotifSignalement.PRIX_SUSPECT,
                "Prix tres en dessous du marche pour cette surface — a verifie."));

        // --- Verification admin de deux annonces ---
        maisonNabeul.setVerifiee(true);
        villaHammamet.setVerifiee(true);
        biens.save(maisonNabeul);
        biens.save(villaHammamet);

        log.info("Jeu de demonstration charge : 4 comptes (1 admin, 2 proprietaires, "
                + "1 client), 6 annonces avancees (photos + GPS + equipements), "
                + "3 messages, 1 signalement, 1 favori, 1 alerte.");
    }

    /** Publication avancee complete. */
    private BienImmobilier publier(Utilisateur proprietaire, String titre,
                                   String description, BigDecimal prix, double surface,
                                   int pieces, TypeBien type, String rue,
                                   String cp, String ville, String tel, String whatsapp,
                                   double lat, double lng, List<String> photos,
                                   Set<String> equipements, Integer sallesBain,
                                   Integer etage, Integer annee, int vues,
                                   boolean coupDeCoeur, boolean verifiee) {
        BienImmobilier b = new BienImmobilier();
        b.setTitre(titre);
        b.setDescription(description);
        b.setPrix(prix);
        b.setSurface(surface);
        b.setNbPieces(pieces);
        b.setTypeBien(type);
        b.getAdresse().setRue(rue);
        b.getAdresse().setCodePostal(cp);
        b.getAdresse().setVille(ville);
        b.setTelephone(tel);
        b.setWhatsapp(whatsapp);
        b.setProprietaire(proprietaire);
        b.setStatut(StatutBien.DISPONIBLE);
        b.setLatitude(lat);
        b.setLongitude(lng);
        b.setPhotos(new java.util.ArrayList<>(photos));
        b.setEquipements(new java.util.LinkedHashSet<>(equipements));
        b.setNbSallesBain(sallesBain);
        b.setEtage(etage);
        b.setAnneeConstruction(annee);
        b.setVues(vues);
        b.setCoupDeCoeur(coupDeCoeur);
        b.setVerifiee(verifiee);
        return biens.save(b);
    }
}
