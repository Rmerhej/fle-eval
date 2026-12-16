package fr.fle.evaluations.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Outils de normalisation et de découpage de texte en français. */
public final class Texte {

    private static final Pattern TROU = Pattern.compile("\\[([^\\]]*)]");

    private Texte() {}

    /** Minuscules, apostrophes et espaces unifiés, espaces superflus retirés. */
    public static String normaliser(String s) {
        if (s == null) return "";
        String r = s.replace('’', '\'').replace('‘', '\'').replace('`', '\'').replace('ʼ', '\'')
                .replace(' ', ' ').replace(' ', ' ')
                .replace('«', '"').replace('»', '"').replace('“', '"').replace('”', '"')
                .replace('–', '-').replace('—', '-')
                .toLowerCase(Locale.FRENCH);
        r = r.replaceAll("\\s+", " ").trim();
        r = r.replaceAll("\\s*'\\s*", "'");
        r = r.replaceAll("\\s*-\\s*", "-");
        return r;
    }

    /** Normalise et retire la ponctuation de fin (. ! ? …) et les espaces avant la ponctuation. */
    public static String normaliserReponse(String s) {
        String r = normaliser(s);
        r = r.replaceAll("\\s+([,;:!?.])", "$1");
        r = r.replaceAll("[.!?…]+$", "").trim();
        return r;
    }

    public static String sansAccents(String s) {
        String r = s.replace("œ", "oe").replace("æ", "ae");
        return Normalizer.normalize(r, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** Découpe "a|b|c" en alternatives non vides. */
    public static List<String> alternatives(String s) {
        if (s == null) return List.of();
        return Arrays.stream(s.split("\\|")).map(String::trim).filter(x -> !x.isEmpty()).toList();
    }

    /** Mots pour la dictée : ponctuation ignorée, élisions séparées (j'ai → j' + ai). */
    public static List<String> mots(String s) {
        String r = normaliser(s);
        r = r.replaceAll("[^\\p{L}\\p{N}'\\-]+", " ");
        r = r.replace("'", "' ");
        List<String> mots = new ArrayList<>();
        for (String m : r.trim().split("\\s+")) {
            String t = m.replaceAll("^-+|-+$", "");
            if (!t.isEmpty()) mots.add(t);
        }
        return mots;
    }

    /** Segment d'un texte à trous : soit du texte, soit un trou numéroté. */
    public record Segment(String texte, boolean trou, int index, List<String> reponses) {}

    public static List<Segment> segmentsATrous(String enonce) {
        List<Segment> segments = new ArrayList<>();
        if (enonce == null) return segments;
        Matcher m = TROU.matcher(enonce);
        int pos = 0;
        int index = 0;
        while (m.find()) {
            if (m.start() > pos) segments.add(new Segment(enonce.substring(pos, m.start()), false, -1, List.of()));
            segments.add(new Segment(null, true, index++, alternatives(m.group(1))));
            pos = m.end();
        }
        if (pos < enonce.length()) segments.add(new Segment(enonce.substring(pos), false, -1, List.of()));
        return segments;
    }

    public static List<List<String>> reponsesDesTrous(String enonce) {
        return segmentsATrous(enonce).stream().filter(Segment::trou).map(Segment::reponses).toList();
    }

    /** Remplace chaque trou par sa première réponse (pour afficher la phrase corrigée). */
    public static String phraseCorrigee(String enonce) {
        StringBuilder sb = new StringBuilder();
        for (Segment s : segmentsATrous(enonce)) {
            sb.append(s.trou() ? (s.reponses().isEmpty() ? "" : s.reponses().getFirst()) : s.texte());
        }
        return sb.toString();
    }
}
