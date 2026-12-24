package com.agence.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Stockage des images envoyees par les utilisateurs :
 *
 * <ul>
 *   <li>annonces : {@code uploads/biens/…} (1 a 8 photos) ;</li>
 *   <li>messagerie : {@code uploads/messages/…} (photo jointe).</li>
 * </ul>
 *
 * <p>REGLES DE SECURITE : type image uniquement (jpg, png, webp, gif),
 * taille maximum 5 Mo, nom genere par le serveur (jamais le nom du
 * fichier client — pas de traversal possible).</p>
 */
@Service
public class StorageService {

    public static final long TAILLE_MAX = 5 * 1024 * 1024; // 5 Mo
    private static final Set<String> TYPES_AUTORISES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif");

    @Value("${app.upload-dir:uploads}")
    private String baseDir;

    /**
     * Enregistre une image et retourne son chemin RELATIF
     * (ex. {@code biens/ab12…​.jpg}) a stocker en base et a afficher
     * via {@code /uploads/<chemin>}.
     */
    public String enregistrer(MultipartFile fichier, String sousDossier) {
        if (fichier == null || fichier.isEmpty()) {
            throw new IllegalArgumentException("Aucune image envoyee.");
        }
        if (fichier.getSize() > TAILLE_MAX) {
            throw new IllegalArgumentException(
                    "Image trop lourde (5 Mo maximum) : " + fichier.getOriginalFilename());
        }
        String type = fichier.getContentType() == null ? "" : fichier.getContentType().toLowerCase(Locale.ROOT);
        if (!TYPES_AUTORISES.contains(type)) {
            throw new IllegalArgumentException(
                    "Format d'image non autorise (jpg, png, webp ou gif).");
        }

        String extension = switch (type) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };
        String nomFichier = UUID.randomUUID() + extension;

        try {
            Path dossier = Paths.get(baseDir, sousDossier).toAbsolutePath().normalize();
            Files.createDirectories(dossier);
            Path destination = dossier.resolve(nomFichier).normalize();
            try (var in = fichier.getInputStream()) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return sousDossier + "/" + nomFichier;
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'enregistrer l'image.", e);
        }
    }

    /** Supprime une image stockee (ignore les erreurs). */
    public void supprimer(String cheminRelatif) {
        if (cheminRelatif == null || cheminRelatif.isBlank()) return;
        try {
            Path p = Paths.get(baseDir, cheminRelatif).toAbsolutePath().normalize();
            Files.deleteIfExists(p);
        } catch (IOException ignored) {
        }
    }
}
