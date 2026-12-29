package fr.fle.evaluations.service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Règles et génération des mots de passe. Niveau de la CNIL « avec blocage des essais » :
 * 8 caractères au moins et 3 types de caractères (voir {@link BlocageConnexion}).
 */
public final class MotsDePasse {
    public static final int LONGUEUR_MIN = 8;
    /** Limite de BCrypt. */
    private static final int OCTETS_MAX = 72;

    // Sans les caractères qui se confondent (i, l, o, I, O, 0, 1).
    private static final String MINUSCULES = "abcdefghjkmnpqrstuvwxyz";
    private static final String MAJUSCULES = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String CHIFFRES = "23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private MotsDePasse() {}

    /** Mot de passe provisoire de 10 caractères : minuscules, majuscules et chiffres. */
    public static String provisoire() {
        List<Character> c = new ArrayList<>(List.of(tirer(MINUSCULES), tirer(MAJUSCULES), tirer(CHIFFRES)));
        while (c.size() < 10) c.add(tirer(MINUSCULES + MAJUSCULES + CHIFFRES));
        Collections.shuffle(c, RANDOM);
        StringBuilder sb = new StringBuilder();
        c.forEach(sb::append);
        return sb.toString();
    }

    /** Code d'apprenant, sans rapport avec son nom : « fle-7k3m ». */
    public static String code() {
        StringBuilder sb = new StringBuilder("fle-");
        for (int i = 0; i < 4; i++) sb.append(tirer(MINUSCULES + CHIFFRES));
        return sb.toString();
    }

    public static boolean assezSolide(String mdp) {
        if (mdp == null || mdp.length() < LONGUEUR_MIN || mdp.getBytes(StandardCharsets.UTF_8).length > OCTETS_MAX) return false;
        int types = 0;
        if (mdp.chars().anyMatch(Character::isLowerCase)) types++;
        if (mdp.chars().anyMatch(Character::isUpperCase)) types++;
        if (mdp.chars().anyMatch(Character::isDigit)) types++;
        if (mdp.chars().anyMatch(c -> !Character.isLetterOrDigit(c))) types++;
        return types >= 3;
    }

    private static char tirer(String alphabet) { return alphabet.charAt(RANDOM.nextInt(alphabet.length())); }
}
