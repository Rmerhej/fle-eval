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
    static final String TITRE_MAGASIN = "Au magasin – Faire ses courses (A1)";
    static final String TITRE_TRANSPORTS = "Les transports – Se déplacer en ville (A1)";
    static final String TITRE_EVAL_G_1 = "Eval-G-1";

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
        m.put("magasin", new Modele(TITRE_MAGASIN, this::magasin));
        m.put("transports", new Modele(TITRE_TRANSPORTS, this::transports));
        m.put("eval-g-1", new Modele(TITRE_EVAL_G_1, this::evalG1));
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
        new Ex(e, "Vocabulaire : la nourriture", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "La nourriture." + consigne)
                .image(image("pomme"), "une pomme")
                .image(image("banane"), "une banane")
                .image(image("baguette"), "une baguette|un pain")
                .image(image("fromage"), "un fromage|du fromage")
                .image(image("oeuf"), "un œuf|un oeuf")
                .image(image("carotte"), "une carotte");
        new Ex(e, "Vocabulaire : la maison et les objets", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "La maison et les objets." + consigne)
                .image(image("maison"), "une maison")
                .image(image("chaise"), "une chaise")
                .image(image("lit"), "un lit")
                .image(image("cle"), "une clé|une clef")
                .image(image("livre"), "un livre")
                .image(image("telephone"), "un téléphone|un portable|un smartphone|un téléphone portable");
        new Ex(e, "Vocabulaire : les animaux et la rue", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les animaux et la rue." + consigne)
                .image(image("chat"), "un chat")
                .image(image("chien"), "un chien")
                .image(image("poisson"), "un poisson")
                .image(image("voiture"), "une voiture")
                .image(image("velo"), "un vélo|une bicyclette")
                .image(image("arbre"), "un arbre");
        new Ex(e, "Vocabulaire : les affaires personnelles", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les affaires personnelles." + consigne)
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
        new Ex(e, "Vocabulaire : la table et la cuisine", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "La table et la cuisine." + consigne)
                .image(image("assiette"), "une assiette|une assiette et des couverts|des couverts")
                .image(image("couverts"), "une fourchette et un couteau|des couverts|un couteau et une fourchette")
                .image(image("cuillere"), "une cuillère|une cuiller")
                .image(image("couteau"), "un couteau")
                .image(image("bol"), "un bol")
                .image(image("poele"), "une poêle")
                .image(image("theiere"), "une théière")
                .image(image("sel"), "le sel|du sel|une salière");
        new Ex(e, "Vocabulaire : les boissons", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les boissons." + consigne)
                .image(image("verre-de-vin"), "un verre de vin|un verre|du vin")
                .image(image("biere"), "une bière|un verre de bière|de la bière")
                .image(image("cafe"), "un café|une tasse de café|une tasse")
                .image(image("bouteille"), "une bouteille|une bouteille de champagne|du champagne");
        new Ex(e, "Vocabulaire : les plats", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les plats." + consigne)
                .image(image("salade"), "une salade")
                .image(image("soupe"), "une soupe|un plat|une marmite|un ragoût")
                .image(image("steak"), "un steak|de la viande|un morceau de viande|une viande")
                .image(image("poulet"), "du poulet|une cuisse de poulet|un poulet")
                .image(image("frites"), "des frites")
                .image(image("pates"), "des pâtes|des spaghettis|des spaghetti")
                .image(image("pizza"), "une pizza")
                .image(image("hamburger"), "un hamburger|un burger");
        new Ex(e, "Vocabulaire : les desserts", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les desserts et le petit-déjeuner." + consigne)
                .image(image("gateau"), "un gâteau|une part de gâteau")
                .image(image("glace"), "une glace")
                .image(image("croissant"), "un croissant");
        new Ex(e, "Vocabulaire : au restaurant", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Au restaurant." + consigne)
                .image(image("cuisinier"), "un cuisinier|une cuisinière|un chef|un chef cuisinier")
                .image(image("addition"), "l'addition|une addition|un ticket|une facture|la note");
        return e;
    }

    /** Évaluation pour apprendre : chaque question a une explication, chaque exercice un rappel. */
    private Evaluation evaluationApprentissage(String titre, String description) {
        Evaluation e = new Evaluation();
        e.setTitre(titre);
        e.setDescription(description);
        e.setNiveau(Niveau.A1);
        e.setDureeMinutes(45);
        e.setTentativesMax(3);
        e.setAfficherCorrection(true);
        e.setToleranceAccents(true);
        return e;
    }

    /** Les courses : vocabulaire, rayons, articles partitifs, quantités, prix, phrases utiles. */
    Evaluation magasin() {
        Evaluation e = evaluationApprentissage(TITRE_MAGASIN, """
                Une évaluation pour apprendre : lisez les encadrés « À retenir » avant de répondre.
                Après l'envoi, chaque réponse est corrigée et expliquée (💡). Vous pouvez la refaire 3 fois.
                Durée : 45 minutes. Illustrations : Twemoji (CC BY 4.0).""");

        new Ex(e, "Vocabulaire : les courses", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE,
                "Les objets des courses. Écrivez le nom avec « un », « une » ou « des ».")
                .image(image("caddie"), "un caddie|un chariot|un caddy")
                .expl("On dit « un caddie » ou « un chariot ». On le prend à l'entrée du supermarché.")
                .image(image("panier"), "un panier")
                .expl("Un panier se porte à la main : pratique pour quelques produits.")
                .image(image("porte-monnaie"), "un porte-monnaie|un portefeuille")
                .expl("Le porte-monnaie contient les pièces ; le portefeuille, les billets et les cartes.")
                .image(image("carte-bancaire"), "une carte bancaire|une carte bleue|une carte de crédit|une carte")
                .expl("On paie « par carte » : « Je peux payer par carte ? »")
                .image(image("billets"), "des billets|un billet|de l'argent")
                .expl("On paie « en espèces » (avec des billets et des pièces).")
                .image(image("addition"), "un ticket de caisse|un ticket|un reçu")
                .expl("Le ticket de caisse prouve l'achat : gardez-le pour échanger un produit.")
                .image(image("sacs"), "des sacs|un sac|des sacs de courses")
                .expl("En France, les sacs en plastique sont interdits en caisse : apportez votre sac.")
                .image(image("etiquette"), "une étiquette|un prix|le prix")
                .expl("L'étiquette indique le prix : « Ça coûte combien ? »");

        new Ex(e, "Vocabulaire : les rayons et les commerces", TypeExercice.ASSOCIATION, Competence.VOCABULAIRE, "Les rayons. Où trouve-t-on ces produits ?")
                .retenir("""
                        À retenir : les rayons et les commerces
                        • la boulangerie : le pain, les croissants
                        • la boucherie : la viande
                        • la poissonnerie : le poisson
                        • la crèmerie (ou les produits laitiers) : le lait, le fromage, les yaourts
                        • les fruits et légumes : les pommes, les tomates
                        • les vêtements : les pantalons, les t-shirts""")
                .reponse("le pain", "la boulangerie", 1).expl("Le boulanger fait le pain à la boulangerie.")
                .reponse("un steak", "la boucherie", 1).expl("Le boucher vend la viande à la boucherie.")
                .reponse("le saumon", "la poissonnerie", 1).expl("Le saumon est un poisson : on l'achète à la poissonnerie.")
                .reponse("le lait", "la crèmerie", 1).expl("Le lait, le beurre, le fromage : ce sont des produits laitiers (crèmerie).")
                .reponse("les tomates", "les fruits et légumes", 1).expl("La tomate est un fruit… mais on la trouve au rayon fruits et légumes !")
                .reponse("un pantalon", "les vêtements", 1).expl("Un pantalon, une robe, un t-shirt : ce sont des vêtements.");

        new Ex(e, "Les articles partitifs", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Les articles partitifs. Complétez avec du, de la, de l', des ou de / d'.")
                .retenir("""
                        À retenir : pour une quantité qu'on ne compte pas
                        • du + nom masculin : du pain, du fromage
                        • de la + nom féminin : de la viande, de la confiture
                        • de l' + voyelle ou h : de l'eau, de l'huile
                        • des + pluriel : des tomates, des œufs
                        • Après une négation : de / d' → Je ne veux pas de pain. Il n'y a pas d'eau.""")
                .item("Je voudrais [du] pain, s'il vous plaît.", 1).expl("« pain » est masculin : du pain.")
                .item("Elle achète [de la] viande pour ce soir.", 1).expl("« viande » est féminin : de la viande.")
                .item("Nous prenons [de l']eau minérale.", 1).expl("« eau » commence par une voyelle : de l'eau.")
                .item("Tu achètes [des] tomates ?", 1).expl("« tomates » est au pluriel : des tomates.")
                .item("Non merci, je ne prends pas [de] sucre.", 1).expl("Après une négation (ne… pas), du / de la / des deviennent « de ».")
                .item("Désolé, il n'y a plus [d']œufs.", 1).expl("Négation + voyelle : « d' » → il n'y a plus d'œufs.");

        new Ex(e, "Les quantités", TypeExercice.QCM, Competence.VOCABULAIRE, "Les quantités. Choisissez le bon mot.")
                .retenir("""
                        À retenir : une quantité + de
                        un kilo de pommes · un litre de lait · une bouteille d'eau
                        un paquet de biscuits · une tranche de jambon · une boîte de thon
                        Après une quantité, on dit toujours « de » (pas du, de la, des).""")
                .qcm("Je voudrais un ___ de pommes.", "* kilo\nlitre\npaquet").expl("Les fruits et légumes se pèsent : un kilo, 500 grammes.")
                .qcm("Une ___ d'eau, s'il vous plaît.", "* bouteille\ntranche\nkilo").expl("L'eau est dans une bouteille : une bouteille d'eau.")
                .qcm("Un ___ de lait.", "* litre\nkilo\nmorceau").expl("Les liquides se mesurent en litres.")
                .qcm("Un ___ de biscuits.", "* paquet\nlitre\ntranche").expl("Les biscuits sont vendus en paquet.")
                .qcm("Quatre ___ de jambon.", "* tranches\nbouteilles\nlitres").expl("Le jambon se coupe en tranches.")
                .qcm("Un kilo ___ tomates.", "* de\ndes\ndu").expl("Après une quantité : « de » → un kilo de tomates.");

        new Ex(e, "Compréhension d'un dialogue", TypeExercice.VRAI_FAUX, Competence.COMPREHENSION_ECRITE,
                "Lisez le dialogue à l'épicerie. Puis répondez : vrai ou faux ?")
                .retenir("""
                        — Bonjour monsieur ! Je voudrais un kilo de tomates, s'il vous plaît.
                        — Voilà. Et avec ceci ?
                        — Deux baguettes et une bouteille de lait.
                        — Désolé, il n'y a plus de lait aujourd'hui.
                        — Ce n'est pas grave. Ça fait combien ?
                        — Ça fait 5 euros 40.
                        — Je peux payer par carte ?
                        — Oui, bien sûr. Bonne journée !""")
                .reponse("La cliente achète des tomates.", "vrai", 1).expl("« Je voudrais un kilo de tomates. »")
                .reponse("Elle achète trois baguettes.", "faux", 1).expl("Elle achète deux baguettes.")
                .reponse("Il y a du lait dans le magasin.", "faux", 1).expl("« Il n'y a plus de lait » = il n'y a pas de lait maintenant.")
                .reponse("Elle paie 5,40 €.", "vrai", 1).expl("« Ça fait 5 euros 40 » = 5,40 €.")
                .reponse("Elle paie en espèces.", "faux", 1).expl("Elle paie par carte. « En espèces » = avec des billets et des pièces.");

        new Ex(e, "Les phrases utiles au magasin", TypeExercice.QCM, Competence.COMPREHENSION_ORALE, "Les phrases utiles. Que dites-vous ?")
                .qcm("Vous voulez connaître le prix :", "* C'est combien ?\nOù est-ce ?\nQuelle heure est-il ?")
                .expl("On dit aussi : « Ça coûte combien ? » ou « Ça fait combien ? »")
                .qcm("Vous commandez poliment :", "* Je voudrais un kilo de pommes.\nDonne-moi des pommes.\nPommes !")
                .expl("« Je voudrais » (conditionnel) est la forme polie pour demander.")
                .qcm("Le vendeur dit « Et avec ceci ? ». Il demande :", "* si vous voulez autre chose\nle prix\nvotre nom")
                .expl("« Et avec ceci ? » = « Vous voulez autre chose ? » Réponse : « C'est tout, merci. »")
                .qcm("Vous voulez payer avec votre carte :", "* Je peux payer par carte ?\nJe peux payer à carte ?\nJe peux payer de carte ?")
                .expl("On dit « payer par carte » et « payer en espèces ».")
                .qcm("Vous cherchez le lait :", "* Excusez-moi, où est le rayon des produits laitiers ?\nC'est combien, le lait ?\nJe voudrais payer.")
                .expl("Pour demander où est un produit : « Excusez-moi, où est… ? »");

        new Ex(e, "L'ordre des mots dans la phrase", TypeExercice.REMETTRE_EN_ORDRE, Competence.GRAMMAIRE, "Remettez les mots dans l'ordre.")
                .reponse(null, "Je voudrais un kilo de pommes.", 1).expl("Sujet + verbe + quantité + de + produit.")
                .reponse(null, "Où est le rayon des fruits ?", 1).expl("Question avec « où » : Où + est + le lieu ?")
                .reponse(null, "Je peux payer par carte ?", 1).expl("À l'oral, une question peut garder l'ordre de la phrase normale avec « ? ».");

        new Ex(e, "Les nombres et les prix", TypeExercice.REPONSE_COURTE, Competence.COMPREHENSION_ECRITE,
                "Les prix. Écrivez le prix en chiffres (exemple : deux euros cinquante → 2,50 €).")
                .retenir("""
                        À retenir : en France, on écrit une virgule dans les prix.
                        2,50 € se dit « deux euros cinquante ».
                        70 = soixante-dix · 80 = quatre-vingts · 90 = quatre-vingt-dix""")
                .reponse("cinq euros cinquante", "5,50 €|5,50|5,50€|5.50|5.50 €", 1).expl("cinq = 5, cinquante = 50 → 5,50 €")
                .reponse("douze euros", "12 €|12|12€|12,00 €|12,00", 1).expl("douze = 12 → 12 €")
                .reponse("trois euros quatre-vingt-dix", "3,90 €|3,90|3,90€|3.90|3.90 €", 1).expl("quatre-vingt-dix = 90 → 3,90 €")
                .reponse("un euro soixante-quinze", "1,75 €|1,75|1,75€|1.75|1.75 €", 1).expl("soixante-quinze = 60 + 15 = 75 → 1,75 €");
        return e;
    }

    /** Les transports : vocabulaire, en / à, prendre et aller, au / à la, horaires, situations. */
    Evaluation transports() {
        Evaluation e = evaluationApprentissage(TITRE_TRANSPORTS, """
                Une évaluation pour apprendre : lisez les encadrés « À retenir » avant de répondre.
                Après l'envoi, chaque réponse est corrigée et expliquée (💡). Vous pouvez la refaire 3 fois.
                Durée : 45 minutes. Illustrations : Twemoji (CC BY 4.0).""");

        new Ex(e, "Vocabulaire : les transports", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE,
                "Les moyens de transport. Écrivez le nom avec « un », « une » ou « le », « la ».")
                .image(image("bus"), "un bus|un autobus|le bus").expl("On dit « le bus » ou « l'autobus ». On l'attend à l'arrêt de bus.")
                .image(image("metro"), "un métro|le métro").expl("On prend le métro à la station de métro.")
                .image(image("train"), "un train|le train|un tgv").expl("On prend le train à la gare. Le TGV est un train très rapide.")
                .image(image("tramway"), "un tramway|un tram|le tram|le tramway").expl("On dit souvent « le tram ».")
                .image(image("taxi"), "un taxi|le taxi").expl("On appelle un taxi ou on le prend à la station de taxis.")
                .image(image("avion"), "un avion|l'avion").expl("On prend l'avion à l'aéroport.")
                .image(image("bateau"), "un bateau|le bateau").expl("Un grand bateau pour les passagers s'appelle aussi un ferry.")
                .image(image("moto"), "une moto|la moto").expl("Attention : « moto » est féminin → une moto.")
                .image(image("velo"), "un vélo|le vélo|une bicyclette").expl("Dans beaucoup de villes, on peut louer un vélo.")
                .image(image("trottinette"), "une trottinette|la trottinette").expl("La trottinette électrique est très utilisée en ville.")
                .image(image("ticket"), "un ticket|un billet|le ticket|le billet").expl("Ticket de bus ou de métro ; billet de train ou d'avion.")
                .image(image("feu"), "un feu|un feu rouge|un feu tricolore|le feu").expl("Rouge : on s'arrête. Vert : on passe. Orange : attention !")
                .image(image("valise"), "une valise|la valise").expl("On met ses vêtements dans une valise pour voyager.");

        new Ex(e, "Les prépositions en / à", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE, "En ou à ? Complétez.")
                .retenir("""
                        À retenir
                        • EN : on entre dans le véhicule → en bus, en métro, en train, en voiture, en avion, en taxi
                        • À : on est sur le véhicule ou on marche → à pied, à vélo, à moto, à trottinette, à cheval""")
                .item("Je vais au travail [en] bus.", 1).expl("On entre dans le bus : en bus.")
                .item("Elle va à l'école [à] pied.", 1).expl("Toujours « à pied ».")
                .item("Nous partons en vacances [en] avion.", 1).expl("On entre dans l'avion : en avion.")
                .item("Il vient au cours [à] vélo.", 1).expl("On est sur le vélo : à vélo.")
                .item("Je ne prends pas le métro, je viens [en] voiture.", 1).expl("On entre dans la voiture : en voiture.")
                .item("Ils traversent la ville [à] trottinette.", 1).expl("On est debout sur la trottinette : à trottinette.");

        new Ex(e, "Les verbes prendre et aller", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Les verbes prendre et aller. Conjuguez au présent.")
                .retenir("""
                        À retenir : prendre → je prends, tu prends, il/elle prend, nous prenons, vous prenez, ils/elles prennent
                        aller → je vais, tu vas, il/elle va, nous allons, vous allez, ils/elles vont""")
                .item("Je [prends] le bus tous les matins. (prendre)", 1).expl("je prends (avec un -s).")
                .item("Tu [prends] le métro ou le tram ? (prendre)", 1).expl("tu prends (avec un -s).")
                .item("Nous [prenons] un taxi pour aller à la gare. (prendre)", 1).expl("nous prenons (un seul n).")
                .item("Ils [prennent] le train pour Lyon. (prendre)", 1).expl("ils prennent (deux n).")
                .item("Je [vais] à la gare. (aller)", 1).expl("je vais : aller est irrégulier.")
                .item("Vous [allez] où ? (aller)", 1).expl("vous allez.")
                .item("Elles [vont] à l'aéroport. (aller)", 1).expl("elles vont.");

        new Ex(e, "À + article : au, à la, à l'", TypeExercice.QCM, Competence.GRAMMAIRE, "Aller à… Choisissez au, à la ou à l'.")
                .retenir("""
                        À retenir : à + le = au · à + la = à la · à + l' = à l' · à + les = aux
                        Je vais au marché, à la gare, à l'aéroport, aux toilettes.""")
                .qcm("Je vais ___ gare.", "au\n* à la\nà l'").expl("la gare → à la gare.")
                .qcm("Il va ___ aéroport.", "au\nà la\n* à l'").expl("l'aéroport → à l'aéroport.")
                .qcm("Nous allons ___ arrêt de bus.", "au\nà la\n* à l'").expl("l'arrêt → à l'arrêt de bus.")
                .qcm("Tu vas ___ marché ?", "* au\nà la\nà l'").expl("le marché : à + le = au marché.")
                .qcm("Elle va ___ station de métro.", "au\n* à la\nà l'").expl("la station → à la station.");

        new Ex(e, "Compréhension d'un horaire", TypeExercice.VRAI_FAUX, Competence.COMPREHENSION_ECRITE,
                "Lisez les horaires du bus. Puis répondez : vrai ou faux ?")
                .retenir("""
                        BUS n° 12 : Gare → Hôpital
                        Départs de la gare : 7 h 15 – 7 h 45 – 8 h 15, puis toutes les 30 minutes jusqu'à 20 h.
                        Durée du trajet : 20 minutes.
                        Dimanche et jours fériés : pas de bus.
                        Ticket : 1,80 € au distributeur (2,50 € dans le bus).""")
                .reponse("Le premier bus part à 7 h 15.", "vrai", 1).expl("Le premier départ est à 7 h 15.")
                .reponse("Le bus va de l'hôpital à la gare.", "faux", 1).expl("Il va de la gare (départ) à l'hôpital (arrivée).")
                .reponse("Le trajet dure 20 minutes.", "vrai", 1).expl("« Durée du trajet : 20 minutes ».")
                .reponse("On peut prendre le bus le dimanche.", "faux", 1).expl("« Dimanche : pas de bus ».")
                .reponse("Le ticket est moins cher dans le bus.", "faux", 1).expl("Il est plus cher dans le bus (2,50 €) qu'au distributeur (1,80 €).");

        new Ex(e, "Vocabulaire : les situations de transport", TypeExercice.QCM, Competence.VOCABULAIRE, "Dans les transports. Choisissez la bonne réponse.")
                .qcm("Vous voulez acheter un billet de train. Vous allez :", "* au guichet\nà la boulangerie\nau feu rouge")
                .expl("Le guichet est l'endroit où on achète les billets (ou au distributeur automatique).")
                .qcm("« Un aller-retour pour Lyon », c'est un billet pour :", "* aller à Lyon et revenir\naller à Lyon seulement\nvoyager toute l'année")
                .expl("Aller simple = seulement aller. Aller-retour = aller et revenir.")
                .qcm("Le feu est rouge. Les voitures :", "* s'arrêtent\npartent\naccélèrent")
                .expl("Au feu rouge, on s'arrête. Les piétons traversent au feu vert « petit bonhomme ».")
                .qcm("Pour demander le chemin, vous dites :", "* Pardon, où est la gare, s'il vous plaît ?\nC'est combien, la gare ?\nJe voudrais une gare.")
                .expl("« Pardon » ou « Excusez-moi » pour commencer poliment.")
                .qcm("« Valider son ticket », c'est :", "* passer son ticket dans la machine en montant\nacheter un ticket\njeter son ticket")
                .expl("Dans le bus ou le tram, il faut valider son ticket, sinon on peut avoir une amende.");

        new Ex(e, "Les questions (où, quand, combien)", TypeExercice.ASSOCIATION, Competence.COMPREHENSION_ORALE, "À la gare. Associez chaque question à sa réponse.")
                .reponse("Où est l'arrêt de bus ?", "À droite, après la boulangerie.", 1).expl("« Où » demande un lieu.")
                .reponse("À quelle heure part le train ?", "À 10 h 30.", 1).expl("« À quelle heure » demande une heure.")
                .reponse("C'est combien, le ticket ?", "1,80 €.", 1).expl("« C'est combien » demande un prix.")
                .reponse("Vous allez où ?", "Je vais à Marseille.", 1).expl("« Où » + aller : on répond avec une destination.")
                .reponse("Le trajet dure combien de temps ?", "Deux heures.", 1).expl("« Combien de temps » demande une durée.");

        new Ex(e, "L'ordre des mots dans la phrase", TypeExercice.REMETTRE_EN_ORDRE, Competence.GRAMMAIRE, "Remettez les mots dans l'ordre.")
                .reponse(null, "Je prends le bus tous les matins.", 1).expl("Sujet + verbe + complément + moment.")
                .reponse(null, "À quelle heure part le train ?", 1).expl("Après « à quelle heure », le verbe vient avant le sujet : part le train.")
                .reponse(null, "Un aller simple pour Paris, s'il vous plaît.", 1).expl("Phrase utile au guichet.");
        return e;
    }

    /**
     * Eval-G-1 : évaluation générale A1 (grammaire et vocabulaire de base, 13 thèmes).
     * Pas d'encadré « À retenir » pendant l'épreuve : les règles sont données avec la correction.
     */
    Evaluation evalG1() {
        Evaluation e = new Evaluation();
        e.setTitre(TITRE_EVAL_G_1);
        e.setDescription("""
                Évaluation générale de français, niveau A1 : grammaire et vocabulaire de base.
                Lisez bien chaque consigne. Pour les accents, utilisez le clavier en bas de l'écran.
                Après l'envoi, chaque réponse est corrigée et expliquée (💡).
                Vous avez 60 minutes. Bon courage ! Illustrations : Twemoji (CC BY 4.0).""");
        e.setNiveau(Niveau.A1);
        e.setDureeMinutes(60);
        e.setTentativesMax(2);
        e.setAfficherCorrection(true);
        e.setToleranceAccents(true);

        // 1. Le genre
        new Ex(e, "Le genre (masculin / féminin)", TypeExercice.QCM, Competence.GRAMMAIRE, "Le genre. Choisissez « un » ou « une ».")
                .qcm("___ chaise", "un\n* une").expl("« chaise » est féminin : une chaise, la chaise.")
                .qcm("___ bureau", "* un\nune").expl("« bureau » est masculin. Beaucoup de noms en -eau sont masculins : un bureau, un gâteau.")
                .qcm("___ station", "un\n* une").expl("Les noms en -tion sont féminins : une station, une question.");
        new Ex(e, "Le genre (masculin / féminin)", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE, "Le genre. Écrivez le mot au féminin.")
                .item("Il est petit. → Elle est [petite].", 1).expl("En général, on ajoute -e au féminin : petit → petite.")
                .item("C'est un vendeur. → C'est une [vendeuse].", 1).expl("Souvent, -eur devient -euse : vendeur → vendeuse.")
                .item("Il est italien. → Elle est [italienne].", 1).expl("-ien devient -ienne : italien → italienne.");

        // 2. Le nombre
        new Ex(e, "Le nombre (singulier / pluriel)", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE, "Le nombre. Écrivez le mot au pluriel.")
                .item("une table → des [tables]", 1).expl("En général, on ajoute -s au pluriel : des tables.")
                .item("un gâteau → des [gâteaux]", 1).expl("Les noms en -eau prennent un -x : des gâteaux.")
                .item("un animal → des [animaux]", 1).expl("Souvent, -al devient -aux : un animal, des animaux.")
                .item("un bus → des [bus]", 1).expl("Un nom qui finit par -s ne change pas au pluriel : un bus, des bus.")
                .item("Il est grand. → Ils sont [grands].", 1).expl("L'adjectif s'accorde aussi : ils sont grands.");

        // 3. Les verbes et leurs groupes
        new Ex(e, "Les groupes des verbes", TypeExercice.QCM, Competence.GRAMMAIRE, "Les groupes des verbes. À quel groupe appartient le verbe ?")
                .qcm("habiter", "* 1er groupe\n2e groupe\n3e groupe").expl("Les verbes en -er sont du 1er groupe (sauf « aller »).")
                .qcm("finir", "1er groupe\n* 2e groupe\n3e groupe").expl("nous finissons : verbe en -ir avec -iss- → 2e groupe.")
                .qcm("prendre", "1er groupe\n2e groupe\n* 3e groupe").expl("Les verbes en -re sont du 3e groupe.")
                .qcm("partir", "1er groupe\n2e groupe\n* 3e groupe").expl("nous partons (pas de -iss-) : « partir » est du 3e groupe.")
                .qcm("aller", "1er groupe\n2e groupe\n* 3e groupe").expl("Attention : « aller » finit par -er, mais il est irrégulier → 3e groupe.");
        new Ex(e, "La conjugaison au présent", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE, "Les verbes au présent. Conjuguez le verbe entre parenthèses.")
                .item("Nous [parlons] français. (parler)", 1).expl("1er groupe, avec nous : -ons → nous parlons.")
                .item("Tu [travailles] à Paris ? (travailler)", 1).expl("1er groupe, avec tu : -es → tu travailles.")
                .item("Ils [finissent] à 17 heures. (finir)", 1).expl("2e groupe, avec ils : -issent → ils finissent.")
                .item("Vous [choisissez] un dessert ? (choisir)", 1).expl("2e groupe, avec vous : -issez → vous choisissez.")
                .item("Elle [prend] le train. (prendre)", 1).expl("3e groupe : je prends, tu prends, elle prend (sans -s).");

        // 4. Les adjectifs possessifs
        new Ex(e, "Les adjectifs possessifs", TypeExercice.QCM, Competence.GRAMMAIRE, "Les adjectifs possessifs. Choisissez le bon mot.")
                .qcm("J'ai un frère. ___ frère s'appelle Karim.", "* Mon\nMa\nMes").expl("« frère » est masculin singulier : mon frère.")
                .qcm("Tu as une fille ? Comment s'appelle ___ fille ?", "ton\n* ta\ntes").expl("« fille » est féminin singulier : ta fille.")
                .qcm("Je vous présente Anna : c'est ___ amie. (à moi)", "* mon\nma\nmes").expl("Devant une voyelle, on dit « mon » même au féminin : mon amie.")
                .qcm("Léa cherche ___ lunettes. (à elle)", "son\nsa\n* ses").expl("« lunettes » est au pluriel : ses lunettes.")
                .qcm("Nous aimons ___ quartier. (à nous)", "* notre\nnos\nleurs").expl("« quartier » est au singulier : notre quartier.");

        // 5. Les pronoms personnels
        new Ex(e, "Les pronoms personnels", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Les pronoms personnels. Complétez avec : je, tu, elle, nous, ils ou toi.")
                .item("Marie est fatiguée. [Elle] reste à la maison.", 1).expl("Marie → elle.")
                .item("Mes frères sont cuisiniers. [Ils] travaillent au restaurant.", 1).expl("Mes frères → ils (masculin pluriel).")
                .item("Paul et moi, [nous] habitons à Lille.", 1).expl("Paul et moi = nous. Le verbe finit par -ons.")
                .item("Bonjour, [je] suis le nouveau voisin.", 1).expl("« suis » se conjugue avec je : je suis.")
                .item("[Tu] as quel âge ?", 1).expl("« as » (verbe avoir) se conjugue avec tu : tu as.")
                .item("Moi, je m'appelle Ali. Et [toi], comment tu t'appelles ?", 1).expl("Pour insister : moi, je… / toi, tu…");

        // 6. Être et avoir
        new Ex(e, "Les verbes être et avoir", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Être ou avoir ? Complétez avec le bon verbe au présent.")
                .item("Vous [êtes] marié ?", 1).expl("Être marié → vous êtes.")
                .item("J'[ai] deux enfants.", 1).expl("Avoir des enfants → j'ai.")
                .item("Il [a] 35 ans.", 1).expl("Pour l'âge, on utilise « avoir » : il a 35 ans.")
                .item("Nous [sommes] en France.", 1).expl("Être + lieu → nous sommes.")
                .item("Les enfants [ont] faim.", 1).expl("On dit « avoir faim » : ils ont faim.")
                .item("Mes voisins [sont] gentils.", 1).expl("Être + adjectif → ils sont.");

        // 7. La phrase simple
        new Ex(e, "L'ordre des mots dans la phrase", TypeExercice.REMETTRE_EN_ORDRE, Competence.GRAMMAIRE,
                "La phrase simple. Remettez les mots dans l'ordre.")
                .reponse(null, "Mon frère est très grand.", 1).expl("Sujet (mon frère) + verbe (est) + adjectif.")
                .reponse(null, "Ma fille mange une pomme rouge.", 1).expl("Sujet + verbe + complément. La couleur se place après le nom : une pomme rouge.")
                .reponse(null, "Je ne comprends pas.", 1).expl("Négation : ne + verbe + pas.")
                .reponse(null, "Où habite ta sœur ?", 1).expl("Question : où + verbe + sujet ?");

        // 8. Le verbe aller
        new Ex(e, "Le verbe aller", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE, "Complétez avec le verbe aller au présent.")
                .item("Je [vais] à la boulangerie.", 1).expl("je vais")
                .item("Tu [vas] au travail en bus ?", 1).expl("tu vas (avec un -s).")
                .item("Ma mère [va] chez le médecin.", 1).expl("Ma mère = elle → elle va.")
                .item("Nous [allons] au parc.", 1).expl("nous allons")
                .item("Comment [allez]-vous ?", 1).expl("vous allez → Comment allez-vous ?")
                .item("Les enfants [vont] à l'école.", 1).expl("Les enfants = ils → ils vont.");

        // 9. Les directions
        new Ex(e, "Les directions", TypeExercice.QCM, Competence.VOCABULAIRE, "Les directions. Choisissez la bonne réponse.")
                .qcm("Le contraire de « à gauche », c'est :", "* à droite\ntout droit\nderrière").expl("à gauche ← → à droite")
                .qcm("Je ne tourne pas, je continue :", "* tout droit\nà gauche\nà droite").expl("« Tout droit » = sans tourner.")
                .qcm("Prenez la première ___ à gauche.", "* rue\nmaison\nvoiture").expl("On dit : « Prenez la première rue à gauche. »")
                .qcm("Pour aller de l'autre côté de la rue, il faut :", "* traverser la rue\nmonter la rue\nsuivre la rue").expl("Traverser = aller de l'autre côté.");
        Ex itineraire = new Ex(e, "Les directions", TypeExercice.VRAI_FAUX, Competence.COMPREHENSION_ECRITE,
                "Lisez le dialogue. Puis répondez : vrai ou faux ?");
        itineraire.ex.setSupport("""
                — Pardon madame, où est la pharmacie, s'il vous plaît ?
                — Allez tout droit jusqu'au feu. Puis tournez à gauche.
                — D'accord, à gauche au feu.
                — Oui. La pharmacie est à côté de la banque, en face de la poste.
                — C'est loin ?
                — Non, c'est à cinq minutes à pied.""");
        itineraire
                .reponse("Au feu, il faut tourner à droite.", "faux", 1).expl("« Puis tournez à gauche. »")
                .reponse("La pharmacie est à côté de la banque.", "vrai", 1).expl("« La pharmacie est à côté de la banque. »")
                .reponse("La pharmacie est loin.", "faux", 1).expl("« C'est à cinq minutes à pied » : c'est près.");

        // 10. Les parties du corps
        new Ex(e, "Les parties du corps", TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE,
                "Les parties du corps. Écrivez le nom avec « un » ou « une ».")
                .image(image("main"), "une main|la main").expl("une main, deux mains. Attention : « main » est féminin.")
                .image(image("nez"), "un nez|le nez").expl("un nez : le -z ne se prononce pas.")
                .image(image("oreille"), "une oreille|l'oreille").expl("une oreille, deux oreilles. On écoute avec les oreilles.")
                .image(image("oeil"), "un œil|un oeil|l'œil|l'oeil").expl("un œil, deux yeux : le pluriel est irrégulier.")
                .image(image("bouche"), "une bouche|la bouche").expl("On parle et on mange avec la bouche.")
                .image(image("bras"), "un bras|le bras").expl("un bras, deux bras : le mot finit toujours par -s.")
                .image(image("jambe"), "une jambe|la jambe").expl("une jambe, deux jambes.")
                .image(image("pied"), "un pied|le pied").expl("un pied, deux pieds. On va au travail à pied.");

        // 11. Les repères temporels
        new Ex(e, "Les repères temporels", TypeExercice.QCM, Competence.VOCABULAIRE, "Les repères temporels. Choisissez le bon mot.")
                .qcm("___, j'ai travaillé toute la journée.", "* Hier\nDemain\nBientôt").expl("« j'ai travaillé » est au passé : hier.")
                .qcm("___, je vais aller chez le dentiste.", "* Demain\nHier\nAvant-hier").expl("« je vais aller » parle du futur : demain.")
                .qcm("Je prends mon petit-déjeuner le ___.", "* matin\nsoir\naprès-midi").expl("Le petit-déjeuner est le premier repas du jour, le matin.")
                .qcm("Je me lave les mains ___ manger : d'abord les mains, ensuite le repas.", "* avant de\naprès\npendant").expl("D'abord les mains, ensuite le repas : avant de manger.")
                .qcm("Je travaille ___ 9 heures à 17 heures.", "* de\nen\npendant").expl("de (début) … à (fin) : de 9 heures à 17 heures.");

        // 12. Les jours de la semaine
        new Ex(e, "Les jours de la semaine", TypeExercice.TEXTE_A_TROUS, Competence.VOCABULAIRE, "Les jours de la semaine. Écrivez le jour.")
                .item("En France, le premier jour de la semaine est [lundi|le lundi].", 1).expl("lundi, mardi, mercredi, jeudi, vendredi, samedi, dimanche")
                .item("Aujourd'hui, c'est mardi. Demain, c'est [mercredi].", 1).expl("Après mardi, c'est mercredi.")
                .item("Aujourd'hui, c'est samedi. Hier, c'était [vendredi].", 1).expl("Avant samedi, c'est vendredi.")
                .item("Le week-end, c'est samedi et [dimanche].", 1).expl("Le week-end = samedi et dimanche.");

        // 13. Les mois de l'année
        new Ex(e, "Les mois de l'année", TypeExercice.TEXTE_A_TROUS, Competence.VOCABULAIRE, "Les mois de l'année. Écrivez le mois.")
                .item("janvier – [février] – mars", 1).expl("Février est le deuxième mois. Il a 28 ou 29 jours.")
                .item("mars – [avril] – mai", 1).expl("Avril est le quatrième mois.")
                .item("juillet – [août|aout] – septembre", 1).expl("Août est le huitième mois. On peut écrire « août » ou « aout ».")
                .item("septembre – [octobre] – novembre", 1).expl("Octobre est le dixième mois.")
                .item("En France, Noël est le 25 [décembre].", 1).expl("Noël est le 25 décembre, le dernier mois de l'année.");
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
        new Ex(e, "Les verbes être et avoir", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Être et avoir. Complétez avec le verbe être ou avoir au présent.")
                .item("Je [suis] étudiant. J'[ai] 30 ans.", 2)
                .item("Tu [es] fatigué ? Tu [as] faim ?", 2)
                .item("Elle [est] infirmière. Elle [a] deux enfants.", 2)
                .item("Nous [sommes] à Paris. Nous [avons] un petit appartement.", 2)
                .item("Vous [êtes] français ? Vous [avez] un passeport ?", 2)
                .item("Ils [sont] en retard. Ils [ont] un problème avec le bus.", 2);

        // 2. Être ou avoir ?
        new Ex(e, "Les verbes être et avoir", TypeExercice.QCM, Competence.GRAMMAIRE, "Être ou avoir ? Choisissez le bon verbe.")
                .qcm("Marie ___ mariée.", "* est\na")
                .qcm("Nous ___ froid.", "sommes\n* avons")
                .qcm("Mes parents ___ au travail.", "* sont\nont")
                .qcm("Tu ___ un stylo, s'il te plaît ?", "es\n* as")
                .qcm("Je ___ content d'être ici.", "* suis\nai");

        // 3. La phrase simple : ordre des mots
        new Ex(e, "L'ordre des mots dans la phrase", TypeExercice.REMETTRE_EN_ORDRE, Competence.GRAMMAIRE,
                "La phrase simple. Cliquez sur les mots dans le bon ordre.")
                .reponse(null, "Je parle français.", 1)
                .reponse(null, "Paul habite à Lyon.", 1)
                .reponse(null, "Nous mangeons au restaurant.", 1)
                .reponse(null, "Elle a un chat noir.", 1);

        // 4. Le genre : un ou une ?
        new Ex(e, "Le genre (masculin / féminin)", TypeExercice.QCM, Competence.GRAMMAIRE, "Le genre. Masculin ou féminin ? Choisissez « un » ou « une ».")
                .qcm("___ livre", "* un\nune")
                .qcm("___ table", "un\n* une")
                .qcm("___ voiture", "un\n* une")
                .qcm("___ stylo", "* un\nune")
                .qcm("___ maison", "un\n* une")
                .qcm("___ téléphone", "* un\nune");

        // 5. Le genre : adjectifs et noms au féminin
        new Ex(e, "Le genre (masculin / féminin)", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Le genre. Écrivez le mot au féminin.")
                .item("Il est grand. → Elle est [grande].", 1)
                .item("Il est français. → Elle est [française].", 1)
                .item("C'est un étudiant. → C'est une [étudiante].", 1)
                .item("Il est content. → Elle est [contente].", 1)
                .item("C'est un ami. → C'est une [amie].", 1);

        // 6. Le nombre : singulier → pluriel
        new Ex(e, "Le nombre (singulier / pluriel)", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Le nombre. Écrivez le mot au pluriel.")
                .item("un livre → des [livres]", 1)
                .item("une fille → des [filles]", 1)
                .item("le chat → les [chats]", 1)
                .item("un journal → des [journaux]", 1)
                .item("Il est petit. → Ils sont [petits].", 1)
                .item("La pomme est verte. → Les pommes sont [vertes].", 1);

        // 7. Les adjectifs possessifs
        new Ex(e, "Les adjectifs possessifs", TypeExercice.QCM, Competence.GRAMMAIRE, "Les adjectifs possessifs. Choisissez le bon mot.")
                .qcm("C'est ___ sac. (à moi)", "* mon\nma\nmes")
                .qcm("C'est ___ voiture. (à moi)", "mon\n* ma\nmes")
                .qcm("Ce sont ___ clés. (à toi)", "ton\nta\n* tes")
                .qcm("Paul a une sœur. C'est ___ sœur.", "son\n* sa\nses")
                .qcm("Vous avez ___ passeport ?", "* votre\nvos\nton")
                .qcm("Ce sont ___ enfants. (à nous)", "notre\n* nos\nleur")
                .qcm("Ils habitent avec ___ parents.", "leur\n* leurs\nses");

        // 8. La négation simple
        new Ex(e, "La négation", TypeExercice.REPONSE_COURTE, Competence.GRAMMAIRE,
                "La négation. Écrivez la phrase à la forme négative (ne… pas).")
                .reponse("Je parle anglais.", "Je ne parle pas anglais.", 1)
                .reponse("Il est marié.", "Il n'est pas marié.", 1)
                .reponse("J'aime le café.", "Je n'aime pas le café.", 1)
                .reponse("Nous habitons à Paris.", "Nous n'habitons pas à Paris.", 1)
                .reponse("Elle travaille le lundi.", "Elle ne travaille pas le lundi.", 1);

        // 9. Compréhension écrite : tout ensemble
        Ex ce = new Ex(e, "Compréhension d'un texte", TypeExercice.VRAI_FAUX, Competence.COMPREHENSION_ECRITE,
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

        Ex(Evaluation e, String notion, TypeExercice type, Competence c, String consigne) {
            ex.setNotion(notion);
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

        /** Explication pédagogique de la dernière question ajoutée. */
        Ex expl(String explication) {
            ex.getItems().getLast().setExplication(explication);
            return this;
        }

        /** Encadré « À retenir » affiché au-dessus des questions. */
        Ex retenir(String texte) {
            ex.setSupport(texte);
            return this;
        }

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
