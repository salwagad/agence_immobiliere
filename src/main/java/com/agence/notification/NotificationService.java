package com.agence.notification;

/**
 * Port de notification (couche metier, inversion des dependances DIP).
 *
 * <p>Le service métier depend de cette interface et jamais d'une
 * implementation concrète : l'envoi e-mail peut etre remplace par un SMS
 * sans toucher au code existant.</p>
 *
 * <p>REGLE : appele UNIQUEMENT apres un enregistrement reussi — une
 * notification de succes n'est jamais envoyee si la persistance echoue.</p>
 */
public interface NotificationService {

    /** Envoie une notification au destinataire (e-mail, SMS, journal...). */
    void envoyer(String destinataire, String sujet, String message);
}
