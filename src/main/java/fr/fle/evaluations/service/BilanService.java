package fr.fle.evaluations.service;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.TentativeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Bilan d'un apprenant : réussite par notion (grammaire, vocabulaire…) sur la dernière copie rendue
 * de chaque évaluation, avec les erreurs et les rappels utiles pour réviser.
 */
@Service
@RequiredArgsConstructor
public class BilanService {

    /** Seuils de réussite (%). */
    public static final double SEUIL_ACQUIS = 80, SEUIL_A_REVOIR = 60;
    private static final int ERREURS_MAX_PAR_NOTION = 4;

    private final TentativeRepository tentatives;

    public record Erreur(String evaluation, String question, String reponse, String correction, String explication) {}

    public record Notion(String nom, String competence, double points, double pointsMax, int nbQuestions,
                         List<Erreur> erreurs, List<String> rappels) {
        public double getTaux() { return pointsMax == 0 ? 0 : 100 * points / pointsMax; }
        public String getStatut() {
            double t = getTaux();
            return t >= SEUIL_ACQUIS ? "ACQUIS" : t >= SEUIL_A_REVOIR ? "EN_PROGRES" : "A_REVOIR";
        }
    }

    public record Bilan(List<Notion> notions, int nbEvaluations, double moyenneSur20) {
        public List<Notion> aRevoir() { return notions.stream().filter(n -> !n.getStatut().equals("ACQUIS")).toList(); }
        public List<Notion> acquises() { return notions.stream().filter(n -> n.getStatut().equals("ACQUIS")).toList(); }
        public boolean isVide() { return notions.isEmpty(); }
    }

    @Transactional(readOnly = true)
    public Bilan bilan(Utilisateur apprenant) {
        // Dernière copie rendue de chaque évaluation (les tentatives sont triées de la plus récente à la plus ancienne).
        Map<Long, Tentative> dernieres = new LinkedHashMap<>();
        for (Tentative t : tentatives.findByApprenantOrderByDebutDesc(apprenant)) {
            if (t.isTerminee()) dernieres.putIfAbsent(t.getEvaluation().getId(), t);
        }
        Map<String, Acc> parNotion = new LinkedHashMap<>();
        for (Tentative t : dernieres.values()) {
            for (Reponse r : t.getReponses()) {
                if (r.isEnAttente() || r.getPointsMax() <= 0) continue;
                Exercice ex = r.getItem().getExercice();
                String nom = ex.getNotionBilan();
                Acc acc = parNotion.computeIfAbsent(nom.toLowerCase(Locale.FRENCH), k -> new Acc(nom,
                        ex.getCompetence() == null ? null : ex.getCompetence().getLibelle()));
                acc.points += r.getPoints();
                acc.max += r.getPointsMax();
                acc.nb++;
                if (!r.isJuste()) {
                    if (acc.erreurs.size() < ERREURS_MAX_PAR_NOTION) {
                        acc.erreurs.add(new Erreur(t.getEvaluation().getTitre(), question(r.getItem(), ex),
                                r.getValeur() == null || r.getValeur().isBlank() ? "(pas de réponse)" : r.getValeur().replace("\n", " | "),
                                r.getCorrection(), r.getItem().getExplication()));
                    }
                    if (ex.getSupport() != null && ex.getSupport().startsWith("À retenir")) acc.rappels.add(ex.getSupport());
                }
            }
        }
        List<Notion> notions = parNotion.values().stream()
                .map(a -> new Notion(a.nom, a.competence, arrondir(a.points), arrondir(a.max), a.nb,
                        List.copyOf(a.erreurs), List.copyOf(a.rappels)))
                .sorted(Comparator.comparingDouble(Notion::getTaux).thenComparing(Notion::nom))
                .toList();
        double moyenne = dernieres.values().stream().mapToDouble(Tentative::getNoteSur20).average().orElse(0);
        return new Bilan(notions, dernieres.size(), moyenne);
    }

    private static String question(Item item, Exercice ex) {
        String e = item.getEnonce();
        if (e == null || e.isBlank()) return ex.getConsigne();
        return e.replaceAll("\\[[^\\]]*]", "___");
    }

    private static double arrondir(double d) { return Math.round(d * 100) / 100.0; }

    private static final class Acc {
        final String nom, competence;
        double points, max;
        int nb;
        final List<Erreur> erreurs = new ArrayList<>();
        final Set<String> rappels = new LinkedHashSet<>();
        Acc(String nom, String competence) { this.nom = nom; this.competence = competence; }
    }
}
