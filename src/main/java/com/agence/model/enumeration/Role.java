package com.agence.model.enumeration;

/**
 * Roles des utilisateurs (controle d'acces par role — RBAC).
 *
 * <p>Logique SANS intermediaire :</p>
 * <ul>
 *   <li>PROPRIETAIRE : publie et gere lui-meme ses annonces
 *       (telephone + WhatsApp visibles) ;</li>
 *   <li>CLIENT : recherche, consulte et contacte directement le
 *       vendeur (appel, WhatsApp ou messagerie du site) ;</li>
 *   <li>ADMIN : comptes, moderation et statistiques — jamais un
 *       intermediaire dans les echanges.</li>
 * </ul>
 *
 * <p>Le role est attribue a l'inscription (PROPRIETAIRE ou CLIENT) ;
 * seul l'ADMIN peut creer d'autres comptes.</p>
 */
public enum Role {
    CLIENT,
    PROPRIETAIRE,
    ADMIN
}
