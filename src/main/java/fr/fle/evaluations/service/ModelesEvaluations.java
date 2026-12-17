package fr.fle.evaluations.service;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.EvaluationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Évaluations prêtes à l'emploi. Le formateur les ajoute depuis le tableau de bord ;
 * chacune est créée en brouillon pour être relue (et modifiée) avant publication.
 */
@Service
@RequiredArgsConstructor
public class ModelesEvaluations {

    static final String TITRE_A1_BASES = "A1 – Les bases : être, avoir, genre, nombre, possessifs, négation";
    static final String TITRE_A1_IMAGES = "A1 – Le vocabulaire en images : nommer les objets";
    static final String TITRE_RESTAURATION = "Restauration – Le vocabulaire du restaurant en images";

    private final EvaluationRepository evaluations;
    private final StockageService stockage;

    private record Modele(String titre, Supplier<Evaluation> fabrique) {}

    /** Code → libellé affiché dans le menu. */
    public Map<String, String> catalogue() {
        Map<String, String> m = new LinkedHashMap<>();
        modeles().forEach((code, modele) -> m.put(code, modele.titre()));
        return m;
    }

    @Transactional
    public Evaluation creer(String code) {
        Modele modele = modeles().get(code);
        if (modele == null) throw new IllegalArgumentException("Modèle inconnu : " + code);
        return evaluations.save(modele.fabrique().get());
    }

    private Map<String, Modele> modeles() {
        Map<String, Modele> m = new LinkedHashMap<>();
        m.put("a1-bases", new Modele(TITRE_A1_BASES, ModelesEvaluations::a1Bases));
        m.put("a1-images", new Modele(TITRE_A1_IMAGES, this::a1Images));
        m.put("restauration", new Modele(TITRE_RESTAURATION, this::restauration));
        return m;
    }

    /**
     * A1 : vocabulaire du quotidien à partir d'images. Le nom est demandé avec son article (un, une, des)
     * pour travailler aussi le genre et le nombre. Illustrations Twemoji (CC BY 4.0), copiées dans le stockage.
     */
    Evaluation a1Images() {
        Evaluation e = new Evaluation();
        e.setTitre(TITRE_A1_IMAGES);
        e.setDescription("""
                Regardez chaque image et écrivez le nom de l'objet avec « un », « une » ou « des ».
                Exemple : une pomme.
                Pour les accents, utilisez le clavier en bas de l'écran. Vous avez 30 minutes.
                Illustrations : Twemoji (CC BY 4.0).""");
        e.setNiveau(Niveau.A1);
        e.setDureeMinutes(30);
        e.setTentativesMax(2);
        e.setAfficherCorrection(true);
        e.setToleranceAccents(true);

        String consigne = " Écrivez le nom avec « un », « une » ou « des ».";
        new Ex(e, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "La nourriture." + consigne)
                .image(image("pomme"), "une pomme")
                .image(image("banane"), "une banane")
                .image(image("baguette"), "une baguette|un pain")
                .image(image("fromage"), "un fromage|du fromage")
                .image(image("oeuf"), "un œuf|un oeuf")
                .image(image("carotte"), "une carotte");
        new Ex(e, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "La maison et les objets." + consigne)
                .image(image("maison"), "une maison")
                .image(image("chaise"), "une chaise")
                .image(image("lit"), "un lit")
                .image(image("cle"), "une clé|une clef")
                .image(image("livre"), "un livre")
                .image(image("telephone"), "un téléphone|un portable|un smartphone|un téléphone portable");
        new Ex(e, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les animaux et la rue." + consigne)
                .image(image("chat"), "un chat")
                .image(image("chien"), "un chien")
                .image(image("poisson"), "un poisson")
                .image(image("voiture"), "une voiture")
                .image(image("velo"), "un vélo|une bicyclette")
                .image(image("arbre"), "un arbre");
        new Ex(e, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les affaires personnelles." + consigne)
                .image(image("parapluie"), "un parapluie")
                .image(image("lunettes"), "des lunettes|une paire de lunettes")
                .image(image("chaussures"), "des chaussures|des baskets|une paire de chaussures");
        return e;
    }

    /** Vocabulaire de la restauration (A1-A2) : couverts, boissons, plats, desserts, au restaurant. */
    Evaluation restauration() {
        Evaluation e = new Evaluation();
        e.setTitre(TITRE_RESTAURATION);
        e.setDescription("""
                Regardez chaque image et écrivez le nom avec « un », « une », « des » ou « le », « la », « l' ».
                Exemple : une assiette.
                Pour les accents, utilisez le clavier en bas de l'écran. Vous avez 30 minutes.
                Illustrations : Twemoji (CC BY 4.0).""");
        e.setNiveau(Niveau.A1);
        e.setDureeMinutes(30);
        e.setTentativesMax(2);
        e.setAfficherCorrection(true);
        e.setToleranceAccents(true);

        String consigne = " Écrivez le nom avec son article.";
        new Ex(e, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "La table et la cuisine." + consigne)
                .image(image("assiette"), "une assiette|une assiette et des couverts|des couverts")
                .image(image("couverts"), "une fourchette et un couteau|des couverts|un couteau et une fourchette")
                .image(image("cuillere"), "une cuillère|une cuiller")
                .image(image("couteau"), "un couteau")
                .image(image("bol"), "un bol")
                .image(image("poele"), "une poêle")
                .image(image("theiere"), "une théière")
                .image(image("sel"), "le sel|du sel|une salière");
        new Ex(e, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les boissons." + consigne)
                .image(image("verre-de-vin"), "un verre de vin|un verre|du vin")
                .image(image("biere"), "une bière|un verre de bière|de la bière")
                .image(image("cafe"), "un café|une tasse de café|une tasse")
                .image(image("bouteille"), "une bouteille|une bouteille de champagne|du champagne");
        new Ex(e, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les plats." + consigne)
                .image(image("salade"), "une salade")
                .image(image("soupe"), "une soupe|un plat|une marmite|un ragoût")
                .image(image("steak"), "un steak|de la viande|un morceau de viande|une viande")
                .image(image("poulet"), "du poulet|une cuisse de poulet|un poulet")
                .image(image("frites"), "des frites")
                .image(image("pates"), "des pâtes|des spaghettis|des spaghetti")
                .image(image("pizza"), "une pizza")
                .image(image("hamburger"), "un hamburger|un burger");
        new Ex(e, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les desserts et le petit-déjeuner." + consigne)
                .image(image("gateau"), "un gâteau|une part de gâteau")
                .image(image("glace"), "une glace")
                .image(image("croissant"), "un croissant");
        new Ex(e, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Au restaurant." + consigne)
                .image(image("cuisinier"), "un cuisinier|une cuisinière|un chef|un chef cuisinier")
                .image(image("addition"), "l'addition|une addition|un ticket|une facture|la note");
        return e;
    }

    private String image(String nom) {
        try (var in = getClass().getResourceAsStream("/modeles/images/" + nom + ".svg")) {
            if (in == null) throw new IllegalStateException("Image manquante : " + nom);
            return stockage.enregistrer(in.readAllBytes(), "svg");
        } catch (java.io.IOException ex) {
            throw new java.io.UncheckedIOException(ex);
        }
    }

    /** A1 : être et avoir, phrase simple, genre, nombre, adjectifs possessifs, négation simple. */
    static Evaluation a1Bases() {
        Evaluation e = new Evaluation();
        e.setTitre(TITRE_A1_BASES);
        e.setDescription("""
                Cette évaluation vérifie les bases du français, niveau A1.
                Lisez bien chaque consigne. Pour les accents, utilisez le clavier en bas de l'écran.
                Vous avez 45 minutes. Bon courage !""");
        e.setNiveau(Niveau.A1);
        e.setDureeMinutes(45);
        e.setTentativesMax(2);
        e.setAfficherCorrection(true);
        e.setToleranceAccents(true);

        // 1. Être et avoir au présent
        new Ex(e, TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Être et avoir. Complétez avec le verbe être ou avoir au présent.")
                .item("Je [suis] étudiant. J'[ai] 30 ans.", 2)
                .item("Tu [es] fatigué ? Tu [as] faim ?", 2)
                .item("Elle [est] infirmière. Elle [a] deux enfants.", 2)
                .item("Nous [sommes] à Paris. Nous [avons] un petit appartement.", 2)
                .item("Vous [êtes] français ? Vous [avez] un passeport ?", 2)
                .item("Ils [sont] en retard. Ils [ont] un problème avec le bus.", 2);

        // 2. Être ou avoir ?
        new Ex(e, TypeExercice.QCM, Competence.GRAMMAIRE, "Être ou avoir ? Choisissez le bon verbe.")
                .qcm("Marie ___ mariée.", "* est\na")
                .qcm("Nous ___ froid.", "sommes\n* avons")
                .qcm("Mes parents ___ au travail.", "* sont\nont")
                .qcm("Tu ___ un stylo, s'il te plaît ?", "es\n* as")
                .qcm("Je ___ content d'être ici.", "* suis\nai");

        // 3. La phrase simple : ordre des mots
        new Ex(e, TypeExercice.REMETTRE_EN_ORDRE, Competence.GRAMMAIRE,
                "La phrase simple. Cliquez sur les mots dans le bon ordre.")
                .reponse(null, "Je parle français.", 1)
                .reponse(null, "Paul habite à Lyon.", 1)
                .reponse(null, "Nous mangeons au restaurant.", 1)
                .reponse(null, "Elle a un chat noir.", 1);

        // 4. Le genre : un ou une ?
        new Ex(e, TypeExercice.QCM, Competence.GRAMMAIRE, "Le genre. Masculin ou féminin ? Choisissez « un » ou « une ».")
                .qcm("___ livre", "* un\nune")
                .qcm("___ table", "un\n* une")
                .qcm("___ voiture", "un\n* une")
                .qcm("___ stylo", "* un\nune")
                .qcm("___ maison", "un\n* une")
                .qcm("___ téléphone", "* un\nune");

        // 5. Le genre : adjectifs et noms au féminin
        new Ex(e, TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Le genre. Écrivez le mot au féminin.")
                .item("Il est grand. → Elle est [grande].", 1)
                .item("Il est français. → Elle est [française].", 1)
                .item("C'est un étudiant. → C'est une [étudiante].", 1)
                .item("Il est content. → Elle est [contente].", 1)
                .item("C'est un ami. → C'est une [amie].", 1);

        // 6. Le nombre : singulier → pluriel
        new Ex(e, TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Le nombre. Écrivez le mot au pluriel.")
                .item("un livre → des [livres]", 1)
                .item("une fille → des [filles]", 1)
                .item("le chat → les [chats]", 1)
                .item("un journal → des [journaux]", 1)
                .item("Il est petit. → Ils sont [petits].", 1)
                .item("La pomme est verte. → Les pommes sont [vertes].", 1);

        // 7. Les adjectifs possessifs
        new Ex(e, TypeExercice.QCM, Competence.GRAMMAIRE, "Les adjectifs possessifs. Choisissez le bon mot.")
                .qcm("C'est ___ sac. (à moi)", "* mon\nma\nmes")
                .qcm("C'est ___ voiture. (à moi)", "mon\n* ma\nmes")
                .qcm("Ce sont ___ clés. (à toi)", "ton\nta\n* tes")
                .qcm("Paul a une sœur. C'est ___ sœur.", "son\n* sa\nses")
                .qcm("Vous avez ___ passeport ?", "* votre\nvos\nton")
                .qcm("Ce sont ___ enfants. (à nous)", "notre\n* nos\nleur")
                .qcm("Ils habitent avec ___ parents.", "leur\n* leurs\nses");

        // 8. La négation simple
        new Ex(e, TypeExercice.REPONSE_COURTE, Competence.GRAMMAIRE,
                "La négation. Écrivez la phrase à la forme négative (ne… pas).")
                .reponse("Je parle anglais.", "Je ne parle pas anglais.", 1)
                .reponse("Il est marié.", "Il n'est pas marié.", 1)
                .reponse("J'aime le café.", "Je n'aime pas le café.", 1)
                .reponse("Nous habitons à Paris.", "Nous n'habitons pas à Paris.", 1)
                .reponse("Elle travaille le lundi.", "Elle ne travaille pas le lundi.", 1);

        // 9. Compréhension écrite : tout ensemble
        Ex ce = new Ex(e, TypeExercice.VRAI_FAUX, Competence.COMPREHENSION_ECRITE,
                "Lisez le texte. Puis répondez : vrai ou faux ?");
        ce.ex.setSupport("""
                Bonjour ! Je m'appelle Sofia. Je suis italienne et j'ai 28 ans.
                Mon mari s'appelle Marco. Il est cuisinier.
                Nous n'avons pas d'enfants, mais nous avons un chien.
                Nos amis sont français. Ils sont très gentils.""");
        ce.reponse("Sofia est italienne.", "vrai", 1)
          .reponse("Sofia a des enfants.", "faux", 1)
          .reponse("Son mari est cuisinier.", "vrai", 1)
          .reponse("Ils ont un chat.", "faux", 1)
          .reponse("Leurs amis sont français.", "vrai", 1);
        return e;
    }

    /** Petit assistant de saisie d'un exercice. */
    private static final class Ex {
        final Exercice ex = new Exercice();

        Ex(Evaluation e, TypeExercice type, Competence c, String consigne) {
            ex.setEvaluation(e);
            ex.setOrdre(e.getExercices().size() + 1);
            ex.setType(type);
            ex.setCompetence(c);
            ex.setConsigne(consigne);
            e.getExercices().add(ex);
        }

        Ex item(String enonce, double points) { return ajouter(enonce, null, null, points); }
        Ex qcm(String enonce, String options) { return ajouter(enonce, options, null, 1); }
        Ex reponse(String enonce, String reponse, double points) { return ajouter(enonce, null, reponse, points); }

        Ex image(String image, String reponses) {
            ajouter(null, null, reponses, 1);
            ex.getItems().getLast().setImage(image);
            return this;
        }

        private Ex ajouter(String enonce, String options, String reponse, double points) {
            Item i = new Item();
            i.setExercice(ex);
            i.setOrdre(ex.getItems().size() + 1);
            i.setEnonce(enonce);
            i.setOptions(options);
            i.setReponseAttendue(reponse);
            i.setPoints(points);
            ex.getItems().add(i);
            return this;
        }
    }
}
