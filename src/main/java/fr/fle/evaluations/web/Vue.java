package fr.fle.evaluations.web;

import fr.fle.evaluations.model.Exercice;
import fr.fle.evaluations.model.Item;
import fr.fle.evaluations.model.Reponse;
import fr.fle.evaluations.service.Texte;
import org.springframework.stereotype.Component;

import java.util.*;

/** Aides d'affichage utilisées dans les gabarits Thymeleaf via ${@vue...}. */
@Component("vue")
public class Vue {

    public List<Texte.Segment> segments(Item item) {
        return Texte.segmentsATrous(item.getEnonce());
    }

    /** Largeur (en caractères) du champ d'un trou : ne révèle pas exactement la longueur de la réponse. */
    public int largeurTrou(Texte.Segment seg) {
        int l = seg.reponses().stream().mapToInt(String::length).max().orElse(6);
        return Math.max(8, (l / 4 + 2) * 4);
    }

    /** Mots de la phrase mélangés de façon stable (même ordre à chaque rechargement). */
    public List<String> motsMelanges(Item item) {
        String phrase = item.getReponseAttendue() == null ? "" : item.getReponseAttendue().trim();
        List<String> mots = new ArrayList<>(Arrays.asList(phrase.split("\\s+")));
        if (mots.size() < 2) return mots;
        Random r = new Random(item.getId() == null ? 0 : item.getId() * 31 + 7);
        List<String> original = List.copyOf(mots);
        for (int essai = 0; essai < 10 && mots.equals(original); essai++) Collections.shuffle(mots, r);
        return mots;
    }

    /**
     * Ordre d'affichage des options d'un QCM : mélangé pour chaque copie (graine = n° de tentative),
     * stable au rechargement. Renvoie les indices d'origine, qui restent la valeur envoyée.
     */
    public List<Integer> ordreOptions(Item item, Long graine) {
        int n = item.getOptionsAffichees().size();
        List<Integer> ordre = new ArrayList<>();
        for (int i = 0; i < n; i++) ordre.add(i);
        long id = item.getId() == null ? 0 : item.getId();
        long g = graine == null ? 0 : graine;
        Collections.shuffle(ordre, new Random(id * 1_000_003L + g * 7_919L + 13));
        return ordre;
    }

    /** Toutes les réponses de droite d'un exercice d'association, triées alphabétiquement. */
    public List<String> choixAssociation(Exercice ex) {
        return ex.getItems().stream().map(Item::getReponseAttendue).filter(Objects::nonNull)
                .map(String::trim).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    /** Valeurs d'une réponse multiligne (trous). */
    public List<String> lignes(Reponse r) {
        return r == null || r.getValeur() == null ? List.of() : Arrays.asList(r.getValeur().split("\n", -1));
    }

    public String uneLigne(String s) {
        return s == null ? "" : s.replace("\n", " | ");
    }

    /** Nombre à la française sans zéros inutiles : 3 ; 2,5 ; 0,75. */
    public String note(double d) {
        double r = Math.round(d * 100) / 100.0;
        if (r == Math.rint(r)) return String.valueOf((long) r);
        return java.math.BigDecimal.valueOf(r).stripTrailingZeros().toPlainString().replace('.', ',');
    }

    /** Énoncé d'un texte à trous sans les réponses : les [trous] deviennent ___. */
    public String enonceSansReponses(String enonce) {
        return enonce == null ? null : enonce.replaceAll("\\[[^\\]]*]", "___");
    }

    public String duree(long secondes) {
        long m = secondes / 60, s = secondes % 60;
        return m + " min " + (s < 10 ? "0" : "") + s + " s";
    }
}
