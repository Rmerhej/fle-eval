package fr.fle.evaluations.service;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.TentativeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TentativeService {

    /** Marge accordée après la fin du chrono (latence réseau, envoi automatique). */
    private static final int MARGE_SECONDES = 60;

    private final TentativeRepository tentatives;
    private final CorrectionService correction;

    public boolean estAccessible(Evaluation e, Utilisateur u, LocalDateTime maintenant) {
        if (!e.estOuverte(maintenant)) return false;
        return e.getGroupe() == null || e.getGroupe().isBlank()
                || e.getGroupe().equalsIgnoreCase(Objects.requireNonNullElse(u.getGroupe(), ""));
    }

    public long tentativesRestantes(Evaluation e, Utilisateur u) {
        return Math.max(0, e.getTentativesMax() - tentatives.countByEvaluationAndApprenantAndFinIsNotNull(e, u));
    }

    /** L'entraînement (qui montre les réponses) s'ouvre après une première évaluation notée terminée. */
    public boolean entrainementDebloque(Evaluation e, Utilisateur u) {
        return tentatives.countByEvaluationAndApprenantAndFinIsNotNull(e, u) > 0;
    }

    /** Reprend la tentative en cours ou en démarre une nouvelle. */
    @Transactional
    public Tentative demarrer(Evaluation e, Utilisateur u) {
        Optional<Tentative> enCours = tentatives.findFirstByEvaluationAndApprenantAndFinIsNull(e, u);
        if (enCours.isPresent()) return enCours.get();
        if (!estAccessible(e, u, LocalDateTime.now())) throw new IllegalStateException("Cette évaluation n'est pas ouverte.");
        if (tentativesRestantes(e, u) <= 0) throw new IllegalStateException("Vous avez déjà effectué cette évaluation.");
        Tentative t = new Tentative();
        t.setEvaluation(e);
        t.setApprenant(u);
        t.setDebut(LocalDateTime.now());
        t.setScoreMax(e.getPointsMax());
        return tentatives.save(t);
    }

    /** Secondes restantes, ou null si l'évaluation n'est pas chronométrée. */
    public Long secondesRestantes(Tentative t) {
        Integer duree = t.getEvaluation().getDureeMinutes();
        if (duree == null || duree <= 0) return null;
        long ecoule = java.time.Duration.between(t.getDebut(), LocalDateTime.now()).toSeconds();
        return Math.max(0, duree * 60L - ecoule);
    }

    /**
     * Corrige et enregistre la tentative.
     * @param valeurs pour chaque item, les valeurs saisies (plusieurs pour les trous et les QCM multiples)
     */
    @Transactional
    public Tentative soumettre(Tentative t, Map<Long, List<String>> valeurs) {
        if (t.isTerminee()) return t;
        Evaluation e = t.getEvaluation();
        LocalDateTime fin = LocalDateTime.now();
        t.getReponses().clear();
        double score = 0, max = 0;
        boolean enAttente = false;
        for (Exercice ex : e.getExercices()) {
            for (Item item : ex.getItems()) {
                CorrectionService.Resultat r = correction.corriger(item, ex.getType(),
                        valeurs.getOrDefault(item.getId(), List.of()), e.isToleranceAccents());
                Reponse rep = new Reponse();
                rep.setTentative(t);
                rep.setItem(item);
                rep.setValeur(r.valeur());
                rep.setPoints(arrondir(r.points()));
                rep.setPointsMax(r.pointsMax());
                rep.setCorrection(r.correction());
                rep.setEnAttente(r.enAttente());
                t.getReponses().add(rep);
                score += rep.getPoints();
                max += r.pointsMax();
                enAttente |= r.enAttente();
            }
        }
        t.setFin(fin);
        t.setScore(arrondir(score));
        t.setScoreMax(max);
        t.setCorrectionEnAttente(enAttente);
        Integer duree = e.getDureeMinutes();
        t.setHorsDelai(duree != null && duree > 0
                && java.time.Duration.between(t.getDebut(), fin).toSeconds() > duree * 60L + MARGE_SECONDES);
        return tentatives.save(t);
    }

    /** Note manuelle d'une réponse par le formateur, puis recalcul du score. */
    @Transactional
    public void noter(Reponse r, double points, String commentaire) {
        r.setPoints(arrondir(Math.max(0, Math.min(points, r.getPointsMax()))));
        r.setCommentaireFormateur(commentaire == null || commentaire.isBlank() ? null : commentaire.trim());
        r.setEnAttente(false);
        if (r.getItem().getExercice().getType().isCorrectionManuelle()) r.setCorrection("Corrigé par le formateur.");
        Tentative t = r.getTentative();
        t.setScore(arrondir(t.getReponses().stream().mapToDouble(Reponse::getPoints).sum()));
        t.setCorrectionEnAttente(t.getReponses().stream().anyMatch(Reponse::isEnAttente));
        tentatives.save(t);
    }

    static double arrondir(double d) { return Math.round(d * 100) / 100.0; }
}
