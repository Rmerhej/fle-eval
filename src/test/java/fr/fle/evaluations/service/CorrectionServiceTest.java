package fr.fle.evaluations.service;

import fr.fle.evaluations.model.Item;
import fr.fle.evaluations.model.TypeExercice;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CorrectionServiceTest {

    private final CorrectionService service = new CorrectionService();

    private static Item item(String enonce, String options, String reponse, double points) {
        Item i = new Item();
        i.setEnonce(enonce);
        i.setOptions(options);
        i.setReponseAttendue(reponse);
        i.setPoints(points);
        return i;
    }

    @Test
    void texteATrous_notePartielleEtAlternatives() {
        Item i = item("Je [suis allé|suis allée] au marché et j'[ai acheté] du pain.", null, null, 2);
        var r = service.corriger(i, TypeExercice.TEXTE_A_TROUS, List.of("Suis allée", "ai achete"), true);
        // 1 trou juste + 1 trou faux aux accents près (0,5) → 1,5 / 2 × 2 pts
        assertThat(r.points()).isEqualTo(1.5);
        assertThat(r.valeur()).isEqualTo("Suis allée\nai achete");
    }

    @Test
    void texteATrous_sansToleranceAccents() {
        Item i = item("J'[ai acheté] du pain.", null, null, 1);
        assertThat(service.corriger(i, TypeExercice.TEXTE_A_TROUS, List.of("ai achete"), false).points()).isZero();
    }

    @Test
    void apostrophesEtEspacesNormalises() {
        Item i = item("Question", null, "aujourd'hui", 1);
        assertThat(service.corriger(i, TypeExercice.REPONSE_COURTE, List.of("  Aujourd’hui. "), false).points()).isEqualTo(1);
    }

    @Test
    void qcm_simpleEtMultiple() {
        Item simple = item("?", "* oui\nnon", null, 1);
        assertThat(service.corriger(simple, TypeExercice.QCM, List.of("0"), true).points()).isEqualTo(1);
        assertThat(service.corriger(simple, TypeExercice.QCM, List.of("1"), true).points()).isZero();

        Item multiple = item("?", "* a\nb\n* c\nd", null, 2);
        assertThat(service.corriger(multiple, TypeExercice.QCM, List.of("0", "2"), true).points()).isEqualTo(2);
        assertThat(service.corriger(multiple, TypeExercice.QCM, List.of("0"), true).points()).isEqualTo(1);
        // une bonne + une mauvaise : s'annulent
        assertThat(service.corriger(multiple, TypeExercice.QCM, List.of("0", "1"), true).points()).isZero();
    }

    @Test
    void dictee_compteLesErreursMotAMot() {
        Item i = item(null, null, "Le chat dort sur le canapé.", 6);
        assertThat(service.corriger(i, TypeExercice.DICTEE, List.of("le chat dort sur le canapé"), true).points()).isEqualTo(6);
        // 1 mot faux sur 6
        assertThat(service.corriger(i, TypeExercice.DICTEE, List.of("le chat dors sur le canapé"), true).points()).isEqualTo(5);
        // accent manquant : 0,5 erreur
        assertThat(service.corriger(i, TypeExercice.DICTEE, List.of("le chat dort sur le canape"), true).points()).isEqualTo(5.5);
        // mot manquant
        var r = service.corriger(i, TypeExercice.DICTEE, List.of("le chat dort le canapé"), true);
        assertThat(r.points()).isEqualTo(5);
        assertThat(r.correction()).contains("mot manquant : « sur »");
    }

    @Test
    void dictee_elisions() {
        Item i = item(null, null, "J'ai l'habitude.", 3);
        assertThat(service.corriger(i, TypeExercice.DICTEE, List.of("j'ai l'habitude"), true).points()).isEqualTo(3);
    }

    @Test
    void vraiFaux_ordre_association_production() {
        assertThat(service.corriger(item("x", null, "vrai", 1), TypeExercice.VRAI_FAUX, List.of("vrai"), true).points()).isEqualTo(1);
        assertThat(service.corriger(item(null, null, "Je ne mange jamais de viande.", 1), TypeExercice.REMETTRE_EN_ORDRE,
                List.of("Je ne mange jamais de viande"), true).points()).isEqualTo(1);
        assertThat(service.corriger(item("grand", null, "petit", 1), TypeExercice.ASSOCIATION, List.of("petit"), true).points()).isEqualTo(1);
        var p = service.corriger(item("Sujet", null, null, 4), TypeExercice.PRODUCTION_LIBRE, List.of("Bonjour"), true);
        assertThat(p.enAttente()).isTrue();
        assertThat(p.points()).isZero();
    }
}
