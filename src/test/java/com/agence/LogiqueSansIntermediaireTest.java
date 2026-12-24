package com.agence;

import com.agence.model.BienImmobilier;
import com.agence.model.Message;
import com.agence.model.Utilisateur;
import com.agence.model.enumeration.Role;
import com.agence.model.enumeration.StatutBien;
import com.agence.model.enumeration.TypeBien;
import com.agence.repository.BienImmobilierRepository;
import com.agence.repository.MessageRepository;
import com.agence.repository.UtilisateurRepository;
import com.agence.service.BienService;
import com.agence.service.MessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de la LOGIQUE SANS INTERMEDIAIRE du site :
 *
 * <ul>
 *   <li>seul un PROPRIETAIRE publie (pas d'agent, pas d'intermediaire) ;</li>
 *   <li>seul le proprietaire de l'annonce (ou l'admin) la gere ;</li>
 *   <li>louee / vendue = l'annonce QUITTE la recherche ;</li>
 *   <li>remise en ligne = elle reapparait ;</li>
 *   <li>messagerie : envoi direct, pas d'auto-message, compteur de
 *       non-lus, aucun message vide.</li>
 * </ul>
 */
@SpringBootTest
@Transactional
class LogiqueSansIntermediaireTest {

    @Autowired private BienService biens;
    @Autowired private MessageService messages;
    @Autowired private BienImmobilierRepository annonces;
    @Autowired private UtilisateurRepository utilisateurs;
    @Autowired private MessageRepository messageRepo;

    private Utilisateur proprietaire;
    private Utilisateur client;

    @BeforeEach
    void creerComptes() {
        proprietaire = utilisateurs.save(new Utilisateur(
                "Hédi Ben Salah", "hedi-essai@test.tn",
                "hash", Role.PROPRIETAIRE));
        client = utilisateurs.save(new Utilisateur(
                "Mohamed Gharbi", "mohamed-essai@test.tn",
                "hash", Role.CLIENT));
    }

    private BienImmobilier publier() {
        BienImmobilier b = new BienImmobilier();
        b.setTitre("Maison test Nabeul");
        b.setPrix(new BigDecimal("300"));
        b.setSurface(140.0);
        b.setNbPieces(4);
        b.setTypeBien(TypeBien.MAISON);
        b.setTelephone("22123456");
        b.getAdresse().setRue("12 rue de la Corniche");
        b.getAdresse().setCodePostal("8000");
        b.getAdresse().setVille("Nabeul");
        return biens.creer(b, proprietaire);
    }

    // --- Publication ---

    @Test
    @DisplayName("Le proprietaire publie lui-meme : le client ne peut pas publier")
    void seulLeProprietairePublie() {
        BienImmobilier b = new BienImmobilier();
        b.setTitre("Annonce d'un client");
        b.setPrix(new BigDecimal("100"));
        b.setSurface(50.0);
        b.setTypeBien(TypeBien.STUDIO);
        b.setTelephone("22000000");

        assertThrows(IllegalStateException.class,
                () -> biens.creer(b, client),
                "un client ne publie pas : c'est le proprietaire qui vend");
    }

    @Test
    @DisplayName("Une annonce publiee est DISPONIBLE : elle parait dans la recherche")
    void annoncePublieeVisible() {
        BienImmobilier b = publier();
        assertEquals(StatutBien.DISPONIBLE, b.getStatut());
        assertTrue(annonces.rechercher("Nabeul", null, null, null, null)
                .stream().anyMatch(x -> x.getId().equals(b.getId())));
    }

    // --- Gestion : seul le proprietaire de l'annonce ---

    @Test
    @DisplayName("Un autre proprietaire ne peut pas gerer l'annonce d'autrui")
    void gestionReserveeAuProprietaire() {
        BienImmobilier b = publier();
        Utilisateur intrus = utilisateurs.save(new Utilisateur(
                "Intrus", "intrus@test.tn", "hash", Role.PROPRIETAIRE));

        assertThrows(IllegalStateException.class,
                () -> biens.changerStatut(b.getId(), StatutBien.VENDU, intrus));
    }

    @Test
    @DisplayName("Le proprietaire gere librement son annonce")
    void leProprietaireGereSonAnnonce() {
        BienImmobilier b = publier();
        assertDoesNotThrow(() ->
                biens.changerStatut(b.getId(), StatutBien.VENDU, proprietaire));
        assertEquals(StatutBien.VENDU, biens.charger(b.getId()).getStatut());
    }

    // --- Affaire conclue = annonce retiree de la recherche ---

    @Test
    @DisplayName("Louee : l'annonce quitte la recherche")
    void loueeQuitteLaRecherche() {
        BienImmobilier b = publier();
        biens.changerStatut(b.getId(), StatutBien.LOUE, proprietaire);

        assertFalse(annonces.rechercher("Nabeul", null, null, null, null)
                        .stream().anyMatch(x -> x.getId().equals(b.getId())),
                "une offre louee n'est plus proposee");
    }

    @Test
    @DisplayName("Vendue : l'annonce quitte la recherche")
    void vendueQuitteLaRecherche() {
        BienImmobilier b = publier();
        biens.changerStatut(b.getId(), StatutBien.VENDU, proprietaire);

        assertFalse(annonces.rechercher("Nabeul", null, null, null, null)
                .stream().anyMatch(x -> x.getId().equals(b.getId())));
    }

    @Test
    @DisplayName("Retiree (archivee) : l'annonce quitte la recherche")
    void archiveeQuitteLaRecherche() {
        BienImmobilier b = publier();
        biens.changerStatut(b.getId(), StatutBien.ARCHIVE, proprietaire);

        assertFalse(annonces.rechercher("Nabeul", null, null, null, null)
                .stream().anyMatch(x -> x.getId().equals(b.getId())));
    }

    @Test
    @DisplayName("Remise en ligne : l'annonce reapparait dans la recherche")
    void remiseEnLigneReapparait() {
        BienImmobilier b = publier();
        biens.changerStatut(b.getId(), StatutBien.LOUE, proprietaire);
        biens.changerStatut(b.getId(), StatutBien.DISPONIBLE, proprietaire);

        assertTrue(annonces.rechercher("Nabeul", null, null, null, null)
                .stream().anyMatch(x -> x.getId().equals(b.getId())));
    }

    // --- Messagerie : contact direct ---

    @Test
    @DisplayName("Le client ecrit directement au proprietaire (aucun intermediaire)")
    void envoiDirectAuProprietaire() {
        BienImmobilier b = publier();
        Message m = messages.envoyer(client, proprietaire, b,
                "Bonjour, la maison est-elle toujours disponible ?");

        assertNotNull(m.getId());
        assertEquals(client.getId(), m.getExpediteur().getId());
        assertEquals(proprietaire.getId(), m.getDestinataire().getId());
        assertFalse(m.isLu(), "recu = non lu tant que le vendeur n'a pas ouvert");
        assertEquals(1, messages.nonLues(proprietaire.getId()));
        assertEquals(0, messages.nonLues(client.getId()));
    }

    @Test
    @DisplayName("Le proprietaire repond dans le meme fil")
    void reponseDuProprietaire() {
        BienImmobilier b = publier();
        messages.envoyer(client, proprietaire, b, "Toujours disponible ?");
        messages.envoyer(proprietaire, client, b, "Oui, samedi 14h ?");

        List<Message> fil = messages.conversation(
                b.getId(), client.getId(), proprietaire.getId());
        assertEquals(2, fil.size());
        assertEquals(client.getId(), fil.get(0).getExpediteur().getId());
        assertEquals(proprietaire.getId(), fil.get(1).getExpediteur().getId());
    }

    @Test
    @DisplayName("Ouvrir le fil marque les messages comme lus")
    void ouvrirLeFilMarqueLus() {
        BienImmobilier b = publier();
        messages.envoyer(client, proprietaire, b, "Interesse !");
        assertEquals(1, messages.nonLues(proprietaire.getId()));

        messages.marquerCommeLus(proprietaire.getId(), client.getId(), b.getId());
        assertEquals(0, messages.nonLues(proprietaire.getId()));
    }

    @Test
    @DisplayName("Un message vide est refuse")
    void messageVideRefuse() {
        BienImmobilier b = publier();
        assertThrows(IllegalArgumentException.class,
                () -> messages.envoyer(client, proprietaire, b, "   "));
    }

    @Test
    @DisplayName("On ne peut pas s'ecrire a soi-meme")
    void autoMessageRefuse() {
        BienImmobilier b = publier();
        assertThrows(IllegalStateException.class,
                () -> messages.envoyer(proprietaire, proprietaire, b, "Salut moi"));
    }

    @Test
    @DisplayName("La boite aux lettres regroupe les fils par correspondant + annonce")
    void boiteAuxLettres() {
        BienImmobilier b = publier();
        messages.envoyer(client, proprietaire, b, "Bonjour !");
        messages.envoyer(client, proprietaire, b, "Une question en plus...");

        var fils = messages.boiteAuxLettres(proprietaire.getId());
        assertEquals(1, fils.size(), "un seul fil : meme client, meme annonce");
        assertEquals(2, fils.get(0).nonLues);
        assertEquals("Une question en plus...", fils.get(0).dernier.getContenu(),
                "le dernier message du fil est le plus recent");
        assertTrue(messageRepo.count() >= 2);
    }
}
