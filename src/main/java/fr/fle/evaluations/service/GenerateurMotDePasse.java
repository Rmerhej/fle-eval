package fr.fle.evaluations.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/** Mots de passe aléatoires, sans caractères ambigus (0/o, 1/l/i). */
@Component
public class GenerateurMotDePasse {
    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789";
    private final SecureRandom random = new SecureRandom();

    public String generer() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return sb.toString();
    }
}
