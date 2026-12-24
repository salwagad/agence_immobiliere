package com.agence.model.enumeration;

/**
 * Motifs de signalement d'une annonce fausse ou frauduleuse.
 */
public enum MotifSignalement {
    PRIX_SUSPECT,       // prix largement en dessous du marche
    PHOTOS_FAUSSES,     // photos volees ou non conformes
    DEJA_VENDUE,        // le bien n'existe plus
    ANNONCE_DUPLICATA,  // meme annonce publiee plusieurs fois
    CONTENU_FRAUDULEUX, // texte trompeur
    AUTRE
}
