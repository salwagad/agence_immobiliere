package com.agence;

import com.agence.model.BienImmobilier;
import com.agence.model.Utilisateur;
import com.agence.model.enumeration.Role;
import com.agence.model.enumeration.StatutBien;
import com.agence.model.enumeration.TypeBien;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de validation des regles de gestion sur l'entite BienImmobilier.
 *
 * <p>LOGIQUE SANS INTERMEDIAIRE : prix et surface strictement positifs,
 * titre / telephone / proprietaire obligatoires, statut DISPONIBLE par
 * defaut (l'annonce est visible des sa publication).</p>
 */
class BienValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setup() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    private Utilisateur proprietaire() {
        return new Utilisateur("Hédi Ben Salah", "hedi@test.tn",
                "hash", Role.PROPRIETAIRE);
    }

    private BienImmobilier bienValide() {
        BienImmobilier b = new BienImmobilier();
        b.setTitre("Maison familiale a Nabeul");
        b.setPrix(new BigDecimal("300"));
        b.setSurface(140.0);
        b.setNbPieces(4);
        b.setTypeBien(TypeBien.MAISON);
        b.setTelephone("22123456");
        b.setProprietaire(proprietaire()); // proprietaire = compte utilisateur
        return b;
    }

    private Set<ConstraintViolation<BienImmobilier>> violations(BienImmobilier b) {
        return validator.validate(b);
    }

    @Test
    @DisplayName("Une annonce valide n'a aucune violation")
    void annonceValideSansViolation() {
        assertTrue(violations(bienValide()).isEmpty());
    }

    @Test
    @DisplayName("Un prix nul ou negatif est refuse (RG01)")
    void prixNegatifRefuse() {
        BienImmobilier b = bienValide();
        b.setPrix(BigDecimal.ZERO);
        assertFalse(violations(b).isEmpty(), "prix = 0 doit etre refuse");

        b.setPrix(new BigDecimal("-500"));
        assertFalse(violations(b).isEmpty(), "prix negatif doit etre refuse");
    }

    @Test
    @DisplayName("Une surface nulle ou negative est refusee (RG02)")
    void surfaceNegativeRefusee() {
        BienImmobilier b = bienValide();
        b.setSurface(0.0);
        assertFalse(violations(b).isEmpty(), "surface = 0 doit etre refusee");

        b.setSurface(-12.5);
        assertFalse(violations(b).isEmpty(), "surface negative doit etre refusee");
    }

    @Test
    @DisplayName("Le titre est obligatoire")
    void titreObligatoire() {
        BienImmobilier b = bienValide();
        b.setTitre("  ");
        assertFalse(violations(b).isEmpty());
    }

    @Test
    @DisplayName("Le telephone est obligatoire : c'est le contact direct du vendeur")
    void telephoneObligatoire() {
        BienImmobilier b = bienValide();
        b.setTelephone(null);
        assertFalse(violations(b).isEmpty(),
                "sans telephone, le visiteur ne peut pas contacter le vendeur");
    }

    @Test
    @DisplayName("Le proprietaire (compte publient) est obligatoire")
    void proprietaireObligatoire() {
        BienImmobilier b = bienValide();
        b.setProprietaire(null);
        assertFalse(violations(b).isEmpty());
    }

    @Test
    @DisplayName("Une annonce est DISPONIBLE par defaut : elle parait dans la recherche")
    void statutInitialDisponible() {
        BienImmobilier b = bienValide();
        assertEquals(StatutBien.DISPONIBLE, b.getStatut());
        assertTrue(b.estDisponible());
    }

    @Test
    @DisplayName("Une annonce archivee quitte la recherche")
    void bienArchiveIndisponible() {
        BienImmobilier b = bienValide();
        b.archiver();
        assertFalse(b.estDisponible());
        assertEquals(StatutBien.ARCHIVE, b.getStatut());
    }

    @Test
    @DisplayName("Le lien WhatsApp local tunisien est converti en wa.me/216...")
    void lienWhatsAppTunisien() {
        BienImmobilier b = bienValide();
        b.setWhatsapp("98123456"); // 8 chiffres = numero tunisien
        assertEquals("https://wa.me/21698123456", b.lienWhatsApp());

        b.setWhatsapp("+216 98 123 456");
        assertEquals("https://wa.me/21698123456", b.lienWhatsApp());

        b.setWhatsapp(null);
        assertNull(b.lienWhatsApp(), "pas de WhatsApp = pas de bouton vert");
    }
}
