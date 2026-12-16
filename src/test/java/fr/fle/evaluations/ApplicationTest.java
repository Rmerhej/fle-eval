package fr.fle.evaluations;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.EvaluationRepository;
import fr.fle.evaluations.repository.UtilisateurRepository;
import fr.fle.evaluations.service.TentativeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Démarre l'application (H2) avec les données de démo et passe l'évaluation d'exemple. */
@SpringBootTest
@Transactional
class ApplicationTest {

    @Autowired EvaluationRepository evaluations;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired TentativeService service;

    @Test
    void passerEvaluationDemo() {
        Evaluation e = evaluations.findByPublieeTrueOrderByCreeLeDesc().getFirst();
        Utilisateur u = utilisateurs.findByIdentifiant("apprenant").orElseThrow();
        Tentative t = service.demarrer(e, u);

        Map<Long, List<String>> valeurs = new HashMap<>();
        for (Exercice ex : e.getExercices()) {
            for (Item i : ex.getItems()) {
                switch (ex.getType()) {
                    case TEXTE_A_TROUS -> valeurs.put(i.getId(), i.getEnonce().startsWith("Hier")
                            ? List.of("suis allé") : List.of("avons mangé", "avez bu"));
                    case QCM -> valeurs.put(i.getId(), i.isChoixMultiple() ? List.of("0", "2") : List.of("0"));
                    default -> valeurs.put(i.getId(), List.of(i.getReponseAttendue() == null ? "Je m'appelle Amina." : i.getReponseAttendue()));
                }
            }
        }
        t = service.soumettre(t, valeurs);
        assertThat(t.isTerminee()).isTrue();
        assertThat(t.isCorrectionEnAttente()).isTrue();
        // Tout est juste sauf la production libre (4 points, en attente)
        assertThat(t.getScore()).isEqualTo(t.getScoreMax() - 4);

        Reponse prod = t.getReponses().stream().filter(Reponse::isEnAttente).findFirst().orElseThrow();
        service.noter(prod, 3, "Bien, attention aux accords.");
        assertThat(t.getScore()).isEqualTo(t.getScoreMax() - 1);
        assertThat(t.isCorrectionEnAttente()).isFalse();

        // 3 passages autorisés dans la démo : encore 2
        assertThat(service.tentativesRestantes(e, u)).isEqualTo(2);
    }

    @Test
    void evaluationNonPublieeInaccessible() {
        Evaluation e = new Evaluation();
        e.setTitre("Brouillon");
        evaluations.save(e);
        Utilisateur u = utilisateurs.findByIdentifiant("apprenant").orElseThrow();
        assertThatThrownBy(() -> service.demarrer(e, u)).isInstanceOf(IllegalStateException.class);
    }
}
