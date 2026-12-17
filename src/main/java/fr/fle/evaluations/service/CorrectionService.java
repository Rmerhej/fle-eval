package fr.fle.evaluations.service;

import fr.fle.evaluations.model.Item;
import fr.fle.evaluations.model.TypeExercice;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Correction automatique d'un item. Chaque type d'exercice a sa règle de notation.
 */
@Service
public class CorrectionService {

    /** Résultat de la correction d'un item. */
    public record Resultat(double points, double pointsMax, String valeur, String correction, boolean enAttente) {}

    /** Résultat de la comparaison de deux réponses : 1 = juste, 0.5 = juste aux accents près, 0 = faux. */
    static double comparer(Collection<String> attendues, String donnee, boolean toleranceAccents) {
        String d = Texte.normaliserReponse(donnee);
        if (d.isEmpty()) return 0;
        double meilleur = 0;
        for (String a : attendues) {
            String n = Texte.normaliserReponse(a);
            if (n.equals(d)) return 1;
            if (toleranceAccents && Texte.sansAccents(n).equals(Texte.sansAccents(d))) meilleur = 0.5;
        }
        return meilleur;
    }

    public Resultat corriger(Item item, TypeExercice type, List<String> valeurs, boolean toleranceAccents) {
        List<String> v = valeurs == null ? List.of() : valeurs;
        String premiere = v.isEmpty() || v.getFirst() == null ? "" : v.getFirst().trim();
        double max = item.getPoints();
        return switch (type) {
            case TEXTE_A_TROUS -> texteATrous(item, v, toleranceAccents);
            case DICTEE -> dictee(item, premiere, toleranceAccents);
            case QCM -> qcm(item, v);
            case VRAI_FAUX -> {
                String attendu = Texte.normaliser(item.getReponseAttendue());
                boolean juste = !premiere.isEmpty() && Texte.normaliser(premiere).equals(attendu);
                yield new Resultat(juste ? max : 0, max, premiere,
                        juste ? "Bonne réponse." : "Réponse attendue : " + attendu, false);
            }
            case REPONSE_COURTE, ASSOCIATION, IMAGE_NOM -> {
                List<String> alt = Texte.alternatives(item.getReponseAttendue());
                double c = comparer(alt, premiere, toleranceAccents);
                yield new Resultat(c * max, max, premiere, messageSimple(c, alt), false);
            }
            case REMETTRE_EN_ORDRE -> {
                String attendu = item.getReponseAttendue() == null ? "" : item.getReponseAttendue().trim();
                double c = comparer(List.of(attendu), premiere, false);
                yield new Resultat(c * max, max, premiere, messageSimple(c, List.of(attendu)), false);
            }
            case PRODUCTION_LIBRE -> new Resultat(0, max, premiere, "En attente de correction par le formateur.", true);
        };
    }

    private String messageSimple(double c, List<String> attendues) {
        if (c >= 1) return "Bonne réponse.";
        String a = attendues.isEmpty() ? "" : attendues.getFirst();
        if (c > 0) return "Presque : attention aux accents. Réponse attendue : " + a;
        return "Réponse attendue : " + a;
    }

    private Resultat texteATrous(Item item, List<String> valeurs, boolean tol) {
        List<List<String>> trous = Texte.reponsesDesTrous(item.getEnonce());
        double max = item.getPoints();
        if (trous.isEmpty()) return new Resultat(0, max, "", "Aucun trou défini.", false);
        double total = 0;
        List<String> erreurs = new ArrayList<>();
        List<String> donnees = new ArrayList<>();
        for (int i = 0; i < trous.size(); i++) {
            String d = i < valeurs.size() && valeurs.get(i) != null ? valeurs.get(i).trim() : "";
            donnees.add(d);
            double c = comparer(trous.get(i), d, tol);
            total += c;
            if (c < 1) {
                erreurs.add("trou " + (i + 1) + " : « " + (d.isEmpty() ? "—" : d) + " » → « "
                        + trous.get(i).getFirst() + " »" + (c > 0 ? " (accent)" : ""));
            }
        }
        double points = max * total / trous.size();
        String correction = erreurs.isEmpty() ? "Tout est juste."
                : "Phrase corrigée : " + Texte.phraseCorrigee(item.getEnonce()) + "\n" + String.join("\n", erreurs);
        return new Resultat(points, max, String.join("\n", donnees), correction, false);
    }

    private Resultat qcm(Item item, List<String> valeurs) {
        List<String> lignes = item.lignesOptions();
        Set<Integer> correctes = new TreeSet<>();
        for (int i = 0; i < lignes.size(); i++) if (lignes.get(i).startsWith("*")) correctes.add(i);
        Set<Integer> choisies = new TreeSet<>();
        for (String s : valeurs) {
            try { choisies.add(Integer.parseInt(s.trim())); } catch (NumberFormatException | NullPointerException ignored) { }
        }
        double max = item.getPoints();
        List<String> affichees = item.getOptionsAffichees();
        String valeur = String.join(" ; ", choisies.stream().filter(i -> i >= 0 && i < affichees.size()).map(affichees::get).toList());
        String bonnes = String.join(" ; ", correctes.stream().map(affichees::get).toList());
        if (correctes.isEmpty()) return new Resultat(0, max, valeur, "Aucune bonne réponse définie.", false);
        double points;
        if (correctes.size() == 1) {
            points = choisies.equals(correctes) ? max : 0;
        } else {
            long justes = choisies.stream().filter(correctes::contains).count();
            long fausses = choisies.size() - justes;
            points = max * Math.max(0, (double) (justes - fausses) / correctes.size());
        }
        return new Resultat(points, max, valeur,
                points >= max ? "Bonne réponse." : "Réponse(s) attendue(s) : " + bonnes, false);
    }

    /**
     * Dictée : distance d'édition mot à mot (insertion, suppression, substitution = 1 erreur ;
     * erreur d'accent seule = 0,5 si tolérance). Note = points × (1 − erreurs / nombre de mots attendus).
     */
    private Resultat dictee(Item item, String donnee, boolean tol) {
        List<String> a = Texte.mots(item.getReponseAttendue());
        List<String> d = Texte.mots(donnee);
        double max = item.getPoints();
        if (a.isEmpty()) return new Resultat(0, max, donnee, "Aucune transcription définie.", false);
        int n = a.size(), m = d.size();
        double[][] dp = new double[n + 1][m + 1];
        for (int i = 0; i <= n; i++) dp[i][0] = i;
        for (int j = 0; j <= m; j++) dp[0][j] = j;
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                double sub = cout(a.get(i - 1), d.get(j - 1), tol);
                dp[i][j] = Math.min(dp[i - 1][j - 1] + sub, Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1));
            }
        }
        // Reconstitution des erreurs pour le retour à l'apprenant.
        List<String> erreurs = new ArrayList<>();
        int i = n, j = m;
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + cout(a.get(i - 1), d.get(j - 1), tol)) {
                double c = cout(a.get(i - 1), d.get(j - 1), tol);
                if (c > 0) erreurs.add("« " + d.get(j - 1) + " » → « " + a.get(i - 1) + " »" + (c < 1 ? " (accent)" : ""));
                i--; j--;
            } else if (i > 0 && dp[i][j] == dp[i - 1][j] + 1) {
                erreurs.add("mot manquant : « " + a.get(i - 1) + " »");
                i--;
            } else {
                erreurs.add("mot en trop : « " + d.get(j - 1) + " »");
                j--;
            }
        }
        Collections.reverse(erreurs);
        double nbErreurs = dp[n][m];
        double points = max * Math.max(0, 1 - nbErreurs / n);
        String correction = nbErreurs == 0 ? "Aucune faute."
                : formater(nbErreurs) + " erreur(s) sur " + n + " mots.\nTexte : " + item.getReponseAttendue()
                + "\n" + String.join("\n", erreurs);
        return new Resultat(points, max, donnee, correction, false);
    }

    private static double cout(String attendu, String donne, boolean tol) {
        if (attendu.equals(donne)) return 0;
        if (tol && Texte.sansAccents(attendu).equals(Texte.sansAccents(donne))) return 0.5;
        return 1;
    }

    private static String formater(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d).replace('.', ',');
    }
}
