package fr.fle.evaluations.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Stockage des fichiers audio sur disque (volume Docker). */
@Service
public class StockageService {

    private static final Set<String> EXTENSIONS = Set.of("mp3", "wav", "ogg", "m4a", "webm", "aac");
    private static final Set<String> EXTENSIONS_IMAGES = Set.of("png", "jpg", "jpeg", "webp", "gif");

    private final Path racine;

    public StockageService(@Value("${app.stockage:./data/media}") String racine) throws IOException {
        this.racine = Paths.get(racine).toAbsolutePath().normalize();
        Files.createDirectories(this.racine);
    }

    /** Enregistre un fichier audio et renvoie son nom de stockage, ou null si aucun fichier. */
    public String enregistrerAudio(MultipartFile fichier) throws IOException {
        return enregistrer(fichier, EXTENSIONS, "audio");
    }

    /** Enregistre une image (pas de SVG envoyé par l'utilisateur : il peut contenir du script). */
    public String enregistrerImage(MultipartFile fichier) throws IOException {
        return enregistrer(fichier, EXTENSIONS_IMAGES, "d'image");
    }

    /** Enregistre un contenu fourni par l'application (ex. illustrations des modèles). */
    public String enregistrer(byte[] contenu, String extension) throws IOException {
        String nom = UUID.randomUUID() + "." + extension.toLowerCase(Locale.ROOT);
        Files.write(racine.resolve(nom), contenu);
        return nom;
    }

    private String enregistrer(MultipartFile fichier, Set<String> extensions, String quoi) throws IOException {
        if (fichier == null || fichier.isEmpty()) return null;
        String original = fichier.getOriginalFilename() == null ? "" : fichier.getOriginalFilename();
        int point = original.lastIndexOf('.');
        String ext = point < 0 ? "" : original.substring(point + 1).toLowerCase(Locale.ROOT);
        if (!extensions.contains(ext)) {
            throw new IllegalArgumentException("Format " + quoi + " non accepté (" + String.join(", ", extensions) + ").");
        }
        String nom = UUID.randomUUID() + "." + ext;
        try (InputStream in = fichier.getInputStream()) {
            Files.copy(in, racine.resolve(nom), StandardCopyOption.REPLACE_EXISTING);
        }
        return nom;
    }

    public Path chemin(String nom) {
        Path p = racine.resolve(nom).normalize();
        if (!p.startsWith(racine)) throw new IllegalArgumentException("Chemin invalide");
        return p;
    }

    public void supprimer(String nom) {
        if (nom == null) return;
        try { Files.deleteIfExists(chemin(nom)); } catch (IOException ignored) { }
    }
}
