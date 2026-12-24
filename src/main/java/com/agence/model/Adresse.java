package com.agence.model;

import jakarta.persistence.Embeddable;

/**
 * Adresse d'un bien ou d'un proprietaire (attribut embarque).
 *
 * <p>Correspond a la classe Adresse du diagramme de classes (§4.3.2) :
 * BienImmobilier est compose d'une Adresse 1..1.</p>
 */
@Embeddable
public class Adresse {

    private String rue;
    private String codePostal;
    private String ville;
    private String pays = "Tunisie";

    public Adresse() {
    }

    public Adresse(String rue, String codePostal, String ville) {
        this.rue = rue;
        this.codePostal = codePostal;
        this.ville = ville;
    }

    /** Format complet utilise par le moteur de recherche (§3.2 F3.1). */
    public String formatComplete() {
        StringBuilder sb = new StringBuilder();
        if (rue != null && !rue.isBlank()) sb.append(rue).append(", ");
        if (codePostal != null && !codePostal.isBlank()) sb.append(codePostal).append(" ");
        if (ville != null && !ville.isBlank()) sb.append(ville);
        return sb.toString().trim();
    }

    public String getRue() { return rue; }
    public void setRue(String rue) { this.rue = rue; }

    public String getCodePostal() { return codePostal; }
    public void setCodePostal(String codePostal) { this.codePostal = codePostal; }

    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }

    public String getPays() { return pays; }
    public void setPays(String pays) { this.pays = pays; }

    @Override
    public String toString() {
        return formatComplete();
    }
}
