package fr.fle.evaluations;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.UtilisateurRepository;
import fr.fle.evaluations.service.BilanService;
import fr.fle.evaluations.service.ModelesEvaluations;
import fr.fle.evaluations.service.TentativeService;
import fr.fle.evaluations.service.Texte;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/** Bilan par notion : erreurs regroupées, dernière copie prise en compte. */
@SpringBootTest
@Transactional
class BilanTest {

    @Autowired ModelesEvaluations modeles;
    @Autowired TentativeService service;
    @Autowired BilanService bilans;
    @Autowired UtilisateurRepository utilisateurs;

    @Test
    void bilanParNotion_etDerniereCopie() {
        Evaluation e = modeles.creer("magasin");
        e.setPubliee(true);
        Utilisateur u = utilisateurs.findByIdentifiant("apprenant").orElseThrow();
        u.setGroupe(null);

        // L'entraînement (qui montre les réponses) n'est ouvert qu'après une copie notée.
        assertThat(service.entrainementDebloque(e, u)).isFalse();

        // 1re copie : tout juste sauf les partitifs (tous faux).
        Tentative t1 = service.demarrer(e, u);
        assertThat(service.entrainementDebloque(e, u)).isFalse();
        service.soumettre(t1, reponses(e, "Les articles partitifs"));
        assertThat(service.entrainementDebloque(e, u)).isTrue();
        BilanService.Bilan b = bilans.bilan(u);
        BilanService.Notion partitifs = b.notions().getFirst();
        assertThat(partitifs.nom()).isEqualTo("Les articles partitifs");
        assertThat(partitifs.getStatut()).isEqualTo("A_REVOIR");
        assertThat(partitifs.erreurs()).hasSize(4).allSatisfy(err -> assertThat(err.explication()).isNotBlank());
        assertThat(partitifs.rappels()).singleElement().asString().startsWith("À retenir");
        assertThat(b.aRevoir()).hasSize(1);

        // 2e copie, tout juste : seule la dernière compte, tout est acquis.
        Tentative t2 = service.demarrer(e, u);
        service.soumettre(t2, reponses(e, null));
        b = bilans.bilan(u);
        assertThat(b.nbEvaluations()).isEqualTo(1);
        assertThat(b.aRevoir()).isEmpty();
        assertThat(b.moyenneSur20()).isEqualTo(20);
    }

    /** Bonnes réponses partout, sauf pour la notion donnée (réponses fausses). */
    private static Map<Long, List<String>> reponses(Evaluation e, String notionFausse) {
        Map<Long, List<String>> m = new HashMap<>();
        for (Exercice ex : e.getExercices()) {
            for (Item i : ex.getItems()) {
                boolean faux = ex.getNotion().equals(notionFausse);
                List<String> v = switch (ex.getType()) {
                    case TEXTE_A_TROUS -> Texte.reponsesDesTrous(i.getEnonce()).stream().map(l -> faux ? "xxx" : l.getFirst()).toList();
                    case QCM -> {
                        List<String> l = new ArrayList<>();
                        List<String> o = i.lignesOptions();
                        for (int k = 0; k < o.size(); k++) if (o.get(k).startsWith("*")) l.add(String.valueOf(k));
                        yield l;
                    }
                    default -> List.of(faux ? "xxx" : Texte.alternatives(i.getReponseAttendue()).getFirst());
                };
                m.put(i.getId(), v);
            }
        }
        return m;
    }
}
