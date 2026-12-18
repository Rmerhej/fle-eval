package fr.fle.evaluations.web;

import fr.fle.evaluations.model.Item;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class VueTest {
    private final Vue vue = new Vue();

    @Test
    void note() {
        assertThat(vue.note(0)).isEqualTo("0");
        assertThat(vue.note(10)).isEqualTo("10");
        assertThat(vue.note(2.5)).isEqualTo("2,5");
        assertThat(vue.note(0.75)).isEqualTo("0,75");
    }

    @Test
    void enonceSansReponses() {
        assertThat(vue.enonceSansReponses("Je [suis|étais] là.")).isEqualTo("Je ___ là.");
    }

    @Test
    void optionsQcmMelangeesParCopie() {
        Item item = new Item();
        item.setOptions("*bonne\nb\nc\nd");
        Set<Integer> premieres = new HashSet<>();
        for (long t = 1; t <= 40; t++) {
            List<Integer> ordre = vue.ordreOptions(item, t);
            assertThat(ordre).containsExactlyInAnyOrder(0, 1, 2, 3);
            assertThat(vue.ordreOptions(item, t)).isEqualTo(ordre); // stable au rechargement
            premieres.add(ordre.getFirst());
        }
        // La bonne réponse (indice 0) n'est pas toujours en tête.
        assertThat(premieres).hasSizeGreaterThan(2);
    }
}
