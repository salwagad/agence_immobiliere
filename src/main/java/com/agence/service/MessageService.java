package com.agence.service;

import com.agence.model.BienImmobilier;
import com.agence.model.Message;
import com.agence.model.Utilisateur;
import com.agence.notification.NotificationService;
import com.agence.repository.MessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Messagerie interne — CONTACT DIRECT entre visiteur et proprietaire.
 *
 * <p>Le visiteur ecrit au vendeur depuis la fiche de l'annonce ; le
 * proprietaire repond dans le meme fil. Chaque fil est identifie par
 * (annonce, correspondant).</p>
 *
 * <p>REGLES :</p>
 * <ul>
 *   <li>notification e-mail apres enregistrement reussi uniquement ;</li>
 *   <li>un message passe en « lu » des que le destinataire ouvre la
 *       conversation ;</li>
 *   <li>on ne s'ecrit pas soi-meme.</li>
 * </ul>
 */
@Service
public class MessageService {

    private final MessageRepository messages;
    private final NotificationService notification;

    public MessageService(MessageRepository messages, NotificationService notification) {
        this.messages = messages;
        this.notification = notification;
    }

    /** Envoi d'un message TEXTUEL : persistance puis notification (RG11). */
    @Transactional
    public Message envoyer(Utilisateur expediteur, Utilisateur destinataire,
                           BienImmobilier bien, String contenu) {
        return envoyer(expediteur, destinataire, bien, contenu, null);
    }

    /**
     * Envoi d'un message avec PHOTO JOINTE optionnelle : le texte et
     * l'image sont optionnels mais il faut au moins l'un des deux.
     */
    @Transactional
    public Message envoyer(Utilisateur expediteur, Utilisateur destinataire,
                           BienImmobilier bien, String contenu, String image) {
        Message test = new Message(expediteur, destinataire, bien, contenu);
        test.setImage(image);
        if (test.estVide()) {
            throw new IllegalArgumentException(
                    "Ecrivez un message ou joignez une photo.");
        }
        if (contenu != null && contenu.length() > 500) {
            throw new IllegalArgumentException("500 caracteres maximum.");
        }
        if (expediteur.getId().equals(destinataire.getId())) {
            throw new IllegalStateException("Vous ne pouvez pas vous ecrire a vous-meme.");
        }

        Message message = new Message(expediteur, destinataire, bien,
                contenu == null || contenu.isBlank() ? null : contenu.trim());
        message.setImage(image);
        Message enregistre = messages.save(message);

        // RG11 : on notifie APRES la persistance reussie
        notification.envoyer(destinataire.getEmail(),
                "Nouveau message de " + expediteur.getNom() + " — " + bien.getTitre(),
                (message.getContenu() != null ? message.getContenu() : "(photo jointe)"));

        return enregistre;
    }

    /** Fil de discussion complet (ascendant) entre deux personnes. */
    @Transactional(readOnly = true)
    public List<Message> conversation(Long bienId, Long moi, Long autre) {
        return messages.findConversation(bienId, moi, autre);
    }

    /**
     * Boite aux lettres : une entree par conversation (correspondant +
     * annonce) avec le dernier message et le nombre de non-lus.
     */
    @Transactional(readOnly = true)
    public List<Conversation> boiteAuxLettres(Long moi) {
        List<Message> tous = messages
                .findByExpediteurIdOrDestinataireIdOrderByDateEnvoiDesc(moi, moi);

        Map<String, Conversation> fils = new LinkedHashMap<>();
        for (Message m : tous) {
            Utilisateur autre = m.getExpediteur().getId().equals(moi)
                    ? m.getDestinataire() : m.getExpediteur();
            String cle = autre.getId() + "|" + m.getBien().getId();

            Conversation fil = fils.get(cle);
            if (fil == null) {
                fil = new Conversation(autre, m.getBien());
                fils.put(cle, fil);
            }
            if (fil.dernier == null
                    || !fil.dernier.getDateEnvoi().isAfter(m.getDateEnvoi())) {
                fil.dernier = m; // le plus recent (liste triee desc)
            }
            if (!m.isLu() && m.getDestinataire().getId().equals(moi)) {
                fil.nonLues++;
            }
        }
        return new ArrayList<>(fils.values());
    }

    /** Ouvre un fil : tous les messages recus de ce correspondant deviennent lus. */
    @Transactional
    public void marquerCommeLus(Long moi, Long autre, Long bienId) {
        for (Message m : messages.findByDestinataireIdAndExpediteurIdAndBienIdAndLuFalse(
                moi, autre, bienId)) {
            m.setLu(true);
            messages.save(m);
        }
    }

    /** Badge du bandeau : nombre total de messages non lus. */
    public long nonLues(Long moi) {
        return messages.countByDestinataireIdAndLuFalse(moi);
    }

    /** Une conversation de la boite aux lettres. */
    public static class Conversation {
        public final Utilisateur correspondant;
        public final BienImmobilier bien;
        public Message dernier;
        public int nonLues;

        Conversation(Utilisateur correspondant, BienImmobilier bien) {
            this.correspondant = correspondant;
            this.bien = bien;
        }
    }
}
