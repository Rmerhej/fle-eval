package fr.fle.evaluations.config;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.EvaluationRepository;
import fr.fle.evaluations.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Crée le compte administrateur au premier démarrage, et éventuellement des données de démonstration. */
@Component
@RequiredArgsConstructor
@Slf4j
public class DonneesInitiales implements ApplicationRunner {

    private final UtilisateurRepository utilisateurs;
    private final EvaluationRepository evaluations;
    private final PasswordEncoder encoder;

    @Value("${app.admin.identifiant:admin}")
    private String adminIdentifiant;
    @Value("${app.admin.mot-de-passe:admin}")
    private String adminMotDePasse;
    @Value("${app.demo:false}")
    private boolean demo;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!utilisateurs.existsByRole(Role.ADMIN)) {
            Utilisateur a = new Utilisateur();
            a.setIdentifiant(adminIdentifiant);
            a.setMotDePasse(encoder.encode(adminMotDePasse));
            a.setPrenom("Administrateur");
            a.setNom("FLE");
            a.setRole(Role.ADMIN);
            utilisateurs.save(a);
            log.warn("Compte administrateur « {} » créé. Changez son mot de passe s'il s'agit de la valeur par défaut.", adminIdentifiant);
        }
        if (demo && evaluations.count() == 0) creerDemo();
    }

    private void creerDemo() {
        if (!utilisateurs.existsByIdentifiant("apprenant")) {
            Utilisateur u = new Utilisateur();
            u.setIdentifiant("apprenant");
            u.setMotDePasse(encoder.encode("apprenant"));
            u.setPrenom("Amina");
            u.setNom("Démo");
            u.setNiveau(Niveau.A2);
            u.setGroupe("A2 démo");
            utilisateurs.save(u);
        }
        Evaluation e = new Evaluation();
        e.setTitre("Évaluation diagnostique A2 (démo)");
        e.setDescription("Une évaluation d'exemple qui montre les différents types d'exercices.");
        e.setNiveau(Niveau.A2);
        e.setDureeMinutes(30);
        e.setTentativesMax(3);
        e.setPubliee(true);

        Exercice trous = exercice(e, 1, TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Complétez avec le verbe au passé composé.");
        item(trous, "Hier, je [suis allé|suis allée] au marché (aller).", null, null, 1);
        item(trous, "Nous [avons mangé] une pizza et vous [avez bu] un café (manger, boire).", null, null, 2);

        Exercice qcm = exercice(e, 2, TypeExercice.QCM, Competence.VOCABULAIRE, "Choisissez la bonne réponse.");
        item(qcm, "Où achète-t-on du pain ?", "* À la boulangerie\nÀ la pharmacie\nÀ la poste", null, 1);
        item(qcm, "Quels mots sont des moyens de transport ? (plusieurs réponses)", "* le bus\nla fourchette\n* le métro\nle lit", null, 2);

        Exercice ce = exercice(e, 3, TypeExercice.VRAI_FAUX, Competence.COMPREHENSION_ECRITE,
                "Lisez le message puis répondez par vrai ou faux.");
        ce.setSupport("Bonjour Paul,\nJe ne peux pas venir à la réunion de mardi car je suis malade. "
                + "Je serai de retour jeudi.\nÀ bientôt,\nLéa");
        item(ce, "Léa va venir à la réunion.", null, "faux", 1);
        item(ce, "Léa sera de retour jeudi.", null, "vrai", 1);

        Exercice courte = exercice(e, 4, TypeExercice.REPONSE_COURTE, Competence.GRAMMAIRE,
                "Conjuguez le verbe être au présent.");
        item(courte, "Nous ___ contents. (être)", null, "sommes", 1);
        item(courte, "Ils ___ en retard. (être)", null, "sont", 1);

        Exercice ordre = exercice(e, 5, TypeExercice.REMETTRE_EN_ORDRE, Competence.GRAMMAIRE,
                "Remettez les mots dans l'ordre pour former une phrase.");
        item(ordre, null, null, "Je ne mange jamais de viande.", 1);

        Exercice asso = exercice(e, 6, TypeExercice.ASSOCIATION, Competence.VOCABULAIRE,
                "Associez chaque mot à son contraire.");
        item(asso, "grand", null, "petit", 1);
        item(asso, "chaud", null, "froid", 1);
        item(asso, "ouvert", null, "fermé", 1);

        Exercice prod = exercice(e, 7, TypeExercice.PRODUCTION_LIBRE, Competence.PRODUCTION_ECRITE,
                "Présentez-vous en 3 ou 4 phrases (prénom inventé, métier, loisirs). N'écrivez pas votre vrai nom.");
        item(prod, "Votre présentation :", null, null, 4);

        evaluations.save(e);
        log.info("Données de démonstration créées (compte apprenant / apprenant).");
    }

    private Exercice exercice(Evaluation e, int ordre, TypeExercice type, Competence c, String consigne) {
        Exercice ex = new Exercice();
        ex.setEvaluation(e);
        ex.setOrdre(ordre);
        ex.setType(type);
        ex.setCompetence(c);
        ex.setConsigne(consigne);
        e.getExercices().add(ex);
        return ex;
    }

    private void item(Exercice ex, String enonce, String options, String reponse, double points) {
        Item i = new Item();
        i.setExercice(ex);
        i.setOrdre(ex.getItems().size() + 1);
        i.setEnonce(enonce);
        i.setOptions(options);
        i.setReponseAttendue(reponse);
        i.setPoints(points);
        ex.getItems().add(i);
    }
}
