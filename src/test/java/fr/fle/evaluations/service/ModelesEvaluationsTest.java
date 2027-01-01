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
    void a1Images_imagesCopieesEtReponsesAvecArticle(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dossier) throws Exception {
        StockageService stockage = new StockageService(dossier.toString());
        Evaluation e = new ModelesEvaluations(null, stockage).a1Images();
        assertThat(e.getExercices()).allMatch(x -> x.getType() == TypeExercice.IMAGE_NOM);
        List<Item> items = e.getExercices().stream().flatMap(x -> x.getItems().stream()).toList();
        assertThat(items).hasSize(21).allSatisfy(i -> {
            assertThat(i.getImage()).endsWith(".svg");
            assertThat(java.nio.file.Files.size(stockage.chemin(i.getImage()))).isPositive();
        });
        for (Exercice ex : e.getExercices())
            for (Item i : ex.getItems())
                assertThat(correction.corriger(i, ex.getType(), bonnesReponses(ex.getType(), i), false).points()).isEqualTo(1);

        Exercice nourriture = e.getExercices().getFirst();
        Item oeuf = nourriture.getItems().get(4);
        assertThat(correction.corriger(oeuf, TypeExercice.IMAGE_NOM, List.of("Un oeuf"), true).points()).isEqualTo(1);
        Item pomme = nourriture.getItems().getFirst();
        assertThat(correction.corriger(pomme, TypeExercice.IMAGE_NOM, List.of("un pomme"), true).points()).isZero();
    }

    @Test
    void restauration_imagesEtReponses(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dossier) throws Exception {
        StockageService stockage = new StockageService(dossier.toString());
        Evaluation e = new ModelesEvaluations(null, stockage).restauration();
        List<Item> items = e.getExercices().stream().flatMap(x -> x.getItems().stream()).toList();
        assertThat(items).hasSize(25).allSatisfy(i -> assertThat(java.nio.file.Files.size(stockage.chemin(i.getImage()))).isPositive());
        for (Exercice ex : e.getExercices())
            for (Item i : ex.getItems())
                for (String alt : Texte.alternatives(i.getReponseAttendue()))
                    assertThat(correction.corriger(i, ex.getType(), List.of(alt), false).points()).as(alt).isEqualTo(1);
        Item addition = items.getLast();
        assertThat(correction.corriger(addition, TypeExercice.IMAGE_NOM, List.of("L’addition"), false).points()).isEqualTo(1);
    }

    @Test
    void magasinTransportsEtEvalG1_coherents(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dossier) throws Exception {
        StockageService stockage = new StockageService(dossier.toString());
        ModelesEvaluations modeles = new ModelesEvaluations(null, stockage);
        for (Evaluation e : List.of(modeles.magasin(), modeles.transports(), modeles.evalG1(), modeles.depart2027())) {
            for (Exercice ex : e.getExercices()) {
                for (Item i : ex.getItems()) {
                    assertThat(i.getExplication()).as(e.getTitre() + " / " + ex.getConsigne()).isNotBlank();
                    if (i.getImage() != null) assertThat(java.nio.file.Files.size(stockage.chemin(i.getImage()))).isPositive();
                    if (ex.getType() == TypeExercice.PRODUCTION_LIBRE) continue;
                    List<String> bonnes = bonnesReponses(ex.getType(), i);
                    assertThat(correction.corriger(i, ex.getType(), bonnes, false).points())
                            .as(e.getTitre() + " / " + ex.getConsigne() + " / " + i.getEnonce()).isEqualTo(i.getPoints());
                    if (ex.getType() == TypeExercice.REPONSE_COURTE || ex.getType() == TypeExercice.IMAGE_NOM)
                        for (String alt : Texte.alternatives(i.getReponseAttendue()))
                            assertThat(correction.corriger(i, ex.getType(), List.of(alt), false).points()).as(alt).isEqualTo(1);
                }
            }
        }
        // Remettre dans l'ordre : les mots proposés suffisent à reconstituer la phrase.
        var vue = new fr.fle.evaluations.web.Vue();
        for (Evaluation e : List.of(modeles.magasin(), modeles.transports(), modeles.evalG1(), modeles.depart2027()))
            for (Exercice ex : e.getExercices())
                if (ex.getType() == TypeExercice.REMETTRE_EN_ORDRE)
                    for (Item i : ex.getItems()) {
                        i.setId(1L);
                        String phrase = String.join(" ", vue.motsMelanges(i));
                        assertThat(phrase.split(" ")).containsExactlyInAnyOrder(i.getReponseAttendue().split(" "));
                    }
    }

    @Test
    void evalG1_couvreLesTreizeThemes(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dossier) throws Exception {
        Evaluation e = new ModelesEvaluations(null, new StockageService(dossier.toString())).evalG1();
        assertThat(e.getTitre()).isEqualTo("Eval-G-1");
        assertThat(e.getExercices().stream().map(Exercice::getNotion).distinct()).containsExactly(
                "Le genre (masculin / féminin)", "Le nombre (singulier / pluriel)",
                "Les groupes des verbes", "La conjugaison au présent", "Les adjectifs possessifs",
                "Les pronoms personnels", "Les verbes être et avoir", "L'ordre des mots dans la phrase",
                "Le verbe aller", "Les directions", "Les parties du corps", "Les repères temporels",
                "Les jours de la semaine", "Les mois de l'année");
    }

    @Test
    void depart2027_couvreLesDixSeptCours(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dossier) throws Exception {
        Evaluation e = new ModelesEvaluations(null, new StockageService(dossier.toString())).depart2027();
        var questionsParNotion = e.getExercices().stream().collect(java.util.stream.Collectors.groupingBy(
                Exercice::getNotion, java.util.stream.Collectors.summingInt(x -> x.getItems().size())));
        for (int n = 1; n <= 17; n++) {
            String cours = "Cours " + n + " :";
            assertThat(questionsParNotion.keySet()).as(cours).anyMatch(k -> k.startsWith(cours));
        }
        // Au moins 5 questions par cours : une erreur isolée laisse la notion « acquise » (80 %).
        assertThat(questionsParNotion).allSatisfy((notion, nb) -> {
            if (notion.startsWith("Cours")) assertThat(nb).as(notion).isGreaterThanOrEqualTo(5);
        });
        assertThat(e.getDureeMinutes()).isNull();
        assertThat(e.getTentativesMax()).isEqualTo(1);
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
            default -> List.of(Texte.alternatives(i.getReponseAttendue()).getFirst());
        };
    }
}
