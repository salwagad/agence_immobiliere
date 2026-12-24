package com.agence.model.enumeration;

/**
 * Etat du traitement d'un signalement par l'administrateur.
 */
public enum StatutSignalement {
    OUVERT,    // en attente de moderation
    RETRAITE,  // l'annonce a ete retiree du site
    REJETE     // signalement infondé, annonce maintenue
}
