package com.agence.model.enumeration;

/**
 * Cycle de vie d'une annonce immobiliere.
 *
 * <p>LOGIQUE DU SITE :</p>
 * <ul>
 *   <li>DISPONIBLE : l'annonce apparait dans les resultats de recherche ;</li>
 *   <li>LOUE / VENDU : l'affaire est conclue — le proprietaire clique
 *       et l'annonce QUITTE la recherche (« l'offre est retiree parce
 *       qu'elle n'est plus disponible ») ;</li>
 *   <li>ARCHIVE : annonce retiree par le proprietaire (retirer du
 *       marche) ou par la moderation admin.</li>
 * </ul>
 */
public enum StatutBien {
    DISPONIBLE,
    LOUE,
    VENDU,
    ARCHIVE
}
