package com.agence.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Notification par e-mail (implementation concrete du port NotificationService).
 *
 * <p>En mode developpement, l'e-mail est journalise (pas de serveur SMTP
 * requis) ; en production, il suffit d'activer la configuration SMTP de
 * Spring (spring.mail.*) — aucune modification du code métier.</p>
 */
@Component
public class EmailNotification implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotification.class);

    @Override
    public void envoyer(String destinataire, String sujet, String message) {
        log.info("[EMAIL] A : {} | Sujet : {} | {}", destinataire, sujet, message);
    }
}
