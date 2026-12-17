package fr.fle.evaluations.service;

import fr.fle.evaluations.model.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérifie que chaque question du modèle A1 est cohérente : les bonnes réponses obtiennent tous les points. */
class ModelesEvaluationsTest {

    private final CorrectionService correction = new CorrectionService();

    @Test
    void a1_toutesLesBonnesReponsesDonnentLaNoteMaximale() {
        Evaluation e = ModelesEvaluations.a1Bases();
        assertThat(e.getExercices()).hasSize(9);
        double total = 0;
        for (Exercice ex : e.getExercices()) {
            assertThat(ex.getItems()).as(ex.getConsigne()).isNotEmpty();
            for (Item i : ex.getItems()) {
                var r = correction.corriger(i, ex.getType(), bonnesReponses(ex.getType(), i), false);
                assertThat(r.points()).as(ex.getConsigne() + " / " + i.getEnonce()).isEqualTo(i.getPoints());
                total += r.points();
            }
        }
        assertThat(total).isEqualTo(e.getPointsMax());
    }

    @Test
    void a1_erreursTypiquesSanctionnees() {
        Evaluation e = ModelesEvaluations.a1Bases();
        Exercice etreAvoir = e.getExercices().getFirst();
        Item je = etreAvoir.getItems().getFirst(); // Je [suis] étudiant. J'[ai] 30 ans.
        assertThat(correction.corriger(je, etreAvoir.getType(), List.of("suis", "suis"), true).points()).isEqualTo(1);

        Exercice negation = e.getExercices().get(7);
        Item i = negation.getItems().getFirst(); // Je ne parle pas anglais.
        assertThat(correction.corriger(i, negation.getType(), List.of("je ne parle pas anglais"), true).points()).isEqualTo(1);
        assertThat(correction.corriger(i, negation.getType(), List.of("Je parle pas anglais."), true).points()).isZero();
    }

    private static List<String> bonnesReponses(TypeExercice type, Item i) {
        return switch (type) {
            case TEXTE_A_TROUS -> Texte.reponsesDesTrous(i.getEnonce()).stream().map(List::getFirst).toList();
            case QCM -> {
                List<String> l = new ArrayList<>();
                List<String> lignes = i.lignesOptions();
                for (int k = 0; k < lignes.size(); k++) if (lignes.get(k).startsWith("*")) l.add(String.valueOf(k));
                yield l;
            }
            default -> List.of(i.getReponseAttendue());
        };
    }
}
