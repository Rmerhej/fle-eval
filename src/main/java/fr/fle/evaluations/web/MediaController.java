package fr.fle.evaluations.web;

import fr.fle.evaluations.service.StockageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.file.Files;
import java.nio.file.Path;

/** Sert les fichiers audio (aux utilisateurs connectés uniquement). Gère les requêtes Range. */
@Controller
@RequiredArgsConstructor
public class MediaController {
    private final StockageService stockage;

    @GetMapping("/media/{nom:[a-zA-Z0-9\\-]+\\.[a-z0-9]+}")
    public ResponseEntity<Resource> audio(@PathVariable String nom) {
        Path p = stockage.chemin(nom);
        if (!Files.isRegularFile(p)) throw new NonTrouveException();
        Resource r = new FileSystemResource(p);
        return ResponseEntity.ok()
                .header("X-Content-Type-Options", "nosniff")
                // Un SVG ouvert directement ne peut exécuter aucun script.
                .header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; sandbox")
                .header("Cache-Control", "private, max-age=86400")
                .contentType(MediaTypeFactory.getMediaType(r).orElse(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM))
                .body(r);
    }
}
