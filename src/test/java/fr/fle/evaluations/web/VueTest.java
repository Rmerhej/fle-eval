package fr.fle.evaluations.web;

import org.junit.jupiter.api.Test;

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
}
