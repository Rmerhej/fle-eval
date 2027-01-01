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
    static final String TITRE_DEPART_2027 = "Évaluation de départ 2027";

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
        m.put("depart-2027", new Modele(TITRE_DEPART_2027, this::depart2027));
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

    /**
     * Évaluation de départ 2027 : diagnostic sur les 17 cours suivis en 2026 (une notion par cours, pour que
     * le bilan de l'apprenant se lise cours par cours), puis quelques points pas encore vus et deux textes à écrire.
     * Ni limite de temps ni « À retenir » : on mesure ce que l'apprenant sait faire seul.
     */
    Evaluation depart2027() {
        Evaluation e = new Evaluation();
        e.setTitre(TITRE_DEPART_2027);
        e.setDescription("""
                Cette évaluation montre ce que vous savez déjà et ce que nous allons travailler en 2027.
                Ce n'est pas un examen. Répondez seul, sans dictionnaire ni traducteur.
                Vous ne savez pas ? Laissez la réponse vide et continuez.
                Il n'y a pas de limite de temps (environ 1 h 30). Vous pouvez faire une pause.
                Pour les accents, utilisez le clavier en bas de l'écran. Illustrations : Twemoji (CC BY 4.0).""");
        e.setNiveau(Niveau.A1);
        e.setTentativesMax(1);
        e.setAfficherCorrection(true);
        e.setToleranceAccents(true);

        // Cours 1
        String phrase = "Cours 1 : La phrase simple";
        new Ex(e, phrase, TypeExercice.REMETTRE_EN_ORDRE, Competence.GRAMMAIRE, "La phrase simple. Remettez les mots dans l'ordre.")
                .reponse(null, "Ma voisine travaille dans un restaurant.", 1).expl("Sujet (ma voisine) + verbe (travaille) + lieu.")
                .reponse(null, "Nous avons une voiture rouge.", 1).expl("La couleur se place après le nom : une voiture rouge.")
                .reponse(null, "Où est la station de métro ?", 1).expl("Question : où + verbe + sujet ?");
        new Ex(e, phrase, TypeExercice.QCM, Competence.GRAMMAIRE, "La phrase simple. Quelle phrase est correcte ?")
                .qcm("Pour parler du temps :", "* Il fait froid aujourd'hui.\nFait froid aujourd'hui.\nAujourd'hui froid.")
                .expl("En français, la phrase a toujours un sujet et un verbe : il fait froid.")
                .qcm("Pour parler de Léa :", "* Léa est très gentille.\nLéa très gentille.\nLéa gentille est très.")
                .expl("Il faut le verbe « être » entre le nom et l'adjectif : Léa est gentille.");

        // Cours 2
        new Ex(e, "Cours 2 : Les pronoms personnels", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Les pronoms personnels. Complétez avec : elles, ils, moi, nous ou vous.")
                .item("Mes collègues et moi, [nous] travaillons le samedi.", 1).expl("Mes collègues et moi = nous.")
                .item("Sara et Julie sont en vacances. [Elles] rentrent lundi.", 1).expl("Deux femmes → elles.")
                .item("Paul et Anna ont un bébé. [Ils] sont contents.", 1).expl("Un homme et une femme → ils.")
                .item("Toi et Marc, [vous] arrivez à quelle heure ?", 1).expl("Toi et Marc = vous.")
                .item("Il est fatigué, mais [moi], je suis en forme.", 1).expl("Pour insister : moi, je…");

        // Cours 3
        String genreNombre = "Cours 3 : Genre et nombre des noms";
        new Ex(e, genreNombre, TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE, "Le genre. Écrivez « un » ou « une ».")
                .item("[une] maison", 1).expl("« maison » est féminin : une maison.")
                .item("[un] problème", 1).expl("« problème » finit par -e, mais il est masculin : un problème.")
                .item("[une] addition", 1).expl("Les noms en -tion sont féminins : une addition.");
        new Ex(e, genreNombre, TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE, "Le nombre. Écrivez le mot au pluriel.")
                .item("une fourchette → des [fourchettes]", 1).expl("En général, on ajoute -s au pluriel.")
                .item("un couteau → des [couteaux]", 1).expl("Les noms en -eau prennent un -x : des couteaux.")
                .item("un journal → des [journaux]", 1).expl("Souvent, -al devient -aux : des journaux.");

        // Cours 4
        new Ex(e, "Cours 4 : Les adjectifs possessifs", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Les adjectifs possessifs. Complétez avec : mon, ma, mes, ton, ta, tes, son, sa, ses, notre, nos, votre, vos, leur ou leurs.")
                .item("J'ai une sœur. [Ma] sœur s'appelle Lina.", 1).expl("À moi + féminin singulier : ma sœur.")
                .item("Marie a un fils. [Son] fils a cinq ans.", 1).expl("« fils » est masculin : son fils, même si le parent est une femme.")
                .item("Nous avons deux enfants. [Nos] enfants vont à l'école.", 1).expl("À nous + pluriel : nos enfants.")
                .item("Mes voisins ont une voiture. [Leur] voiture est bleue.", 1).expl("À eux + singulier : leur voiture.")
                .item("J'ai une amie. [Mon] amie habite à Lyon.", 1).expl("Devant une voyelle, on dit « mon » même au féminin : mon amie.");

        // Cours 5
        String verbes = "Cours 5 : Les verbes";
        new Ex(e, verbes, TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Les verbes. Écrivez le verbe à l'infinitif. Exemple : je parle → parler.")
                .item("nous mangeons → [manger]", 1).expl("nous mangeons : verbe manger.")
                .item("je prends → [prendre]", 1).expl("je prends : verbe prendre.")
                .item("elle fait → [faire]", 1).expl("elle fait : verbe faire.");
        new Ex(e, verbes, TypeExercice.QCM, Competence.GRAMMAIRE, "Les verbes. À quel groupe appartient le verbe ?")
                .qcm("choisir", "1er groupe\n* 2e groupe\n3e groupe").expl("nous choisissons : verbe en -ir avec -iss- → 2e groupe.")
                .qcm("boire", "1er groupe\n2e groupe\n* 3e groupe").expl("Les verbes en -re sont du 3e groupe.");

        // Cours 6
        new Ex(e, "Cours 6 : La négation simple", TypeExercice.REPONSE_COURTE, Competence.GRAMMAIRE,
                "La négation. Écrivez toute la phrase à la forme négative (ne… pas).")
                .reponse("Je travaille le dimanche.", "Je ne travaille pas le dimanche.", 1).expl("ne + verbe + pas.")
                .reponse("Elle est fatiguée.", "Elle n'est pas fatiguée.", 1).expl("Devant une voyelle, ne devient n'.")
                .reponse("Nous aimons le poisson.", "Nous n'aimons pas le poisson.", 1).expl("n' + aimons + pas. « le » ne change pas après aimer.")
                .reponse("Ils habitent à Paris.", "Ils n'habitent pas à Paris.", 1).expl("Le h de « habiter » est muet : n'habitent pas.")
                .reponse("J'ai une voiture.", "Je n'ai pas de voiture.", 1).expl("Après pas, « une » devient « de » : pas de voiture.");

        // Cours 7
        new Ex(e, "Cours 7 : Les expressions de temps", TypeExercice.QCM, Competence.GRAMMAIRE, "Les expressions de temps. Choisissez le bon mot.")
                .qcm("J'habite en France ___ deux ans, et j'habite toujours ici.", "* depuis\nil y a\ndans").expl("Depuis : l'action continue maintenant.")
                .qcm("J'ai acheté ce téléphone ___ trois jours.", "* il y a\ndans\ndepuis").expl("Il y a + durée : l'action est finie, dans le passé.")
                .qcm("Attends-moi ! J'arrive ___ dix minutes.", "* dans\nil y a\ndepuis").expl("Dans + durée : l'action est dans le futur.")
                .qcm("Hier, j'ai dormi ___ dix heures.", "* pendant\ndans\nil y a").expl("Pendant : la durée, du début à la fin.")
                .qcm("Je suis végétarien : je ne mange ___ de viande.", "* jamais\nsouvent\ntoujours").expl("Ne… jamais = zéro fois.");

        // Cours 8
        String professions = "Cours 8 : Les professions";
        new Ex(e, professions, TypeExercice.ASSOCIATION, Competence.VOCABULAIRE, "Les professions. Qui fait ce travail ?")
                .reponse("Il prépare les plats au restaurant.", "le cuisinier", 1).expl("Le cuisinier travaille en cuisine.")
                .reponse("Il apporte les plats aux clients.", "le serveur", 1).expl("Le serveur travaille en salle.")
                .reponse("Il fait le pain.", "le boulanger", 1).expl("Le boulanger travaille à la boulangerie.")
                .reponse("Il soigne les malades.", "le médecin", 1).expl("Le médecin travaille à l'hôpital ou dans un cabinet.");
        new Ex(e, professions, TypeExercice.TEXTE_A_TROUS, Competence.VOCABULAIRE, "Les professions. Écrivez le mot au féminin.")
                .item("un serveur → une [serveuse]", 1).expl("Souvent, -eur devient -euse : une serveuse.")
                .item("un infirmier → une [infirmière]", 1).expl("-ier devient -ière : une infirmière.");

        // Cours 9
        new Ex(e, "Cours 9 : Être et avoir", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Être et avoir. Conjuguez au présent le verbe entre parenthèses.")
                .item("Tu [es] à la maison ? (être)", 1).expl("être : je suis, tu es, il est, nous sommes, vous êtes, ils sont.")
                .item("Vous [êtes] prêts ? (être)", 1).expl("être avec vous : vous êtes.")
                .item("Mes parents [sont] à Lyon. (être)", 1).expl("Mes parents = ils → ils sont.")
                .item("Nous [avons] un rendez-vous. (avoir)", 1).expl("avoir : j'ai, tu as, il a, nous avons, vous avez, ils ont.")
                .item("Ils [ont] deux filles. (avoir)", 1).expl("avoir avec ils : ils ont. Ne pas confondre avec ils sont.");

        // Cours 10
        new Ex(e, "Cours 10 : Le verbe aller", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Complétez avec le verbe aller au présent.")
                .item("Je [vais] au marché.", 1).expl("je vais")
                .item("Tu [vas] où ?", 1).expl("tu vas (avec un -s).")
                .item("Ma fille [va] à l'école à pied.", 1).expl("Ma fille = elle → elle va.")
                .item("Nous [allons] travailler.", 1).expl("nous allons")
                .item("Les clients [vont] payer à la caisse.", 1).expl("Les clients = ils → ils vont.");

        // Cours 11
        String corps = "Cours 11 : Les parties du corps";
        new Ex(e, corps, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Les parties du corps. Écrivez le nom avec « un » ou « une ».")
                .image(image("main"), "une main|la main").expl("Attention : « main » est féminin.")
                .image(image("oeil"), "un œil|un oeil|l'œil|l'oeil").expl("un œil, deux yeux : le pluriel est irrégulier.")
                .image(image("oreille"), "une oreille|l'oreille").expl("On écoute avec les oreilles.")
                .image(image("jambe"), "une jambe|la jambe").expl("une jambe, deux jambes.");
        new Ex(e, corps, TypeExercice.QCM, Competence.VOCABULAIRE, "Les parties du corps. Choisissez le bon mot.")
                .qcm("J'ai trop marché : j'ai mal ___ pieds.", "* aux\nau\nà la").expl("à + les = aux : j'ai mal aux pieds.");

        // Cours 12
        String reperes = "Cours 12 : Les repères temporels";
        new Ex(e, reperes, TypeExercice.TEXTE_A_TROUS, Competence.VOCABULAIRE, "Les repères temporels. Écrivez le jour ou le mois.")
                .item("Aujourd'hui, c'est mercredi. Demain, c'est [jeudi].", 1).expl("lundi, mardi, mercredi, jeudi, vendredi, samedi, dimanche")
                .item("Aujourd'hui, c'est lundi. Hier, c'était [dimanche].", 1).expl("Avant lundi, c'est dimanche.")
                .item("juin – [juillet] – août", 1).expl("Juillet est le septième mois.");
        new Ex(e, reperes, TypeExercice.QCM, Competence.VOCABULAIRE, "Les repères temporels. Choisissez la bonne réponse.")
                .qcm("Il est 14 h 30. Il est :", "* deux heures et demie\nquatre heures et demie\ndeux heures et quart").expl("14 h = deux heures de l'après-midi ; 30 minutes = et demie.")
                .qcm("Je me lève. ___, je prends une douche.", "* Ensuite\nHier\nAvant-hier").expl("Ensuite (ou puis) introduit l'action suivante.");

        // Cours 13 : point signalé comme difficile, donc plus de questions
        new Ex(e, "Cours 13 : Être ou avoir (emploi)", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Être ou avoir ? Choisissez le bon verbe et écrivez-le au présent.")
                .item("Ma fille [a] sept ans.", 1).expl("Pour l'âge, on utilise avoir : elle a sept ans.")
                .item("Je [suis] fatigué ce soir.", 1).expl("Être + adjectif : je suis fatigué.")
                .item("Les clients [ont] faim.", 1).expl("avoir faim : ils ont faim.")
                .item("Nous [sommes] en retard.", 1).expl("être en retard : nous sommes en retard.")
                .item("Tu [as] froid ? Ferme la fenêtre.", 1).expl("avoir froid, avoir chaud : tu as froid.")
                .item("Vous [avez] besoin d'aide ?", 1).expl("avoir besoin de : vous avez besoin d'aide.")
                .item("Mon père [est] malade.", 1).expl("Être + adjectif : il est malade.")
                .item("Il [a] mal au dos.", 1).expl("avoir mal à : il a mal au dos.");

        // Cours 14
        String chiffres = "Cours 14 : Les chiffres";
        new Ex(e, chiffres, TypeExercice.REPONSE_COURTE, Competence.VOCABULAIRE, "Les chiffres. Écrivez le nombre en chiffres. Exemple : douze → 12.")
                .reponse("soixante-quatorze", "74", 1).expl("60 + 14 = 74")
                .reponse("quatre-vingt-seize", "96", 1).expl("80 + 16 = 96")
                .reponse("trois cent cinq", "305", 1).expl("300 + 5 = 305");
        new Ex(e, chiffres, TypeExercice.REPONSE_COURTE, Competence.VOCABULAIRE, "Les chiffres. Écrivez le nombre en lettres. Exemple : 12 → douze.")
                .reponse("16", "seize", 1).expl("onze, douze, treize, quatorze, quinze, seize")
                .reponse("45", "quarante-cinq|quarante cinq", 1).expl("quarante + cinq : quarante-cinq.")
                .reponse("80", "quatre-vingts|quatre-vingt|quatre vingts|quatre vingt", 1).expl("80 = 4 × 20 : quatre-vingts.");

        // Cours 15 : 4 choix, pour limiter les bonnes réponses au hasard
        String finale = "Cours 15 : Prononciation de la dernière lettre";
        new Ex(e, finale, TypeExercice.QCM, Competence.ORTHOGRAPHE, "La dernière lettre. Lisez les mots à voix basse. Dans quel mot entend-on la dernière lettre ?")
                .qcm("Un seul mot :", "* sac\ntabac\nblanc\nporc").expl("On entend le c de « sac ». Il est muet dans tabac, blanc et porc.")
                .qcm("Un seul mot :", "* hôtel\npetit\ngrand\ntrop").expl("On entend le l de « hôtel ». Les lettres t, d et p sont souvent muettes à la fin.")
                .qcm("Un seul mot :", "* hiver\nparler\nboulanger\npremier").expl("On entend le r de « hiver ». Dans parler, boulanger et premier, -er se prononce « é ».");
        new Ex(e, finale, TypeExercice.QCM, Competence.ORTHOGRAPHE, "La dernière lettre. Lisez les mots à voix basse. Dans quel mot n'entend-on PAS la dernière lettre ?")
                .qcm("Un seul mot :", "* nez\navec\nneuf\nmer").expl("Le z de « nez » est muet. On entend la fin de avec, neuf et mer.");
        new Ex(e, finale, TypeExercice.QCM, Competence.ORTHOGRAPHE, "La fin des verbes. Choisissez la bonne réponse.")
                .qcm("« ils parlent » : le verbe se prononce comme dans", "* il parle\nnous parlons\nvous parlez\nen parlant").expl("La fin -ent des verbes est muette : il parle et ils parlent se prononcent pareil.");

        // Cours 16 : une notion par temps
        new Ex(e, "Cours 16 : Le présent de l'indicatif", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Le présent. Conjuguez le verbe entre parenthèses.")
                .item("Je [travaille] au centre-ville. (travailler)", 1).expl("1er groupe, avec je : -e → je travaille.")
                .item("Nous [mangeons] à midi. (manger)", 1).expl("On garde le e devant -ons : nous mangeons.")
                .item("Ils [finissent] à 18 heures. (finir)", 1).expl("2e groupe, avec ils : -issent → ils finissent.")
                .item("Vous [prenez] un dessert ? (prendre)", 1).expl("vous prenez (un seul n).")
                .item("Tu [fais] la cuisine ? (faire)", 1).expl("tu fais (avec un -s).");
        new Ex(e, "Cours 16 : Le passé composé", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Le passé composé. Conjuguez le verbe entre parenthèses (deux mots). Exemple : Hier, il a parlé. (parler)")
                .item("Hier, nous [avons mangé] au restaurant. (manger)", 1).expl("avoir au présent + participe passé : nous avons mangé.")
                .item("Samedi, elle [est allée] au marché. (aller)", 1).expl("Aller se conjugue avec être, et le participe s'accorde : elle est allée.")
                .item("Ils [ont fini] le travail à 18 heures. (finir)", 1).expl("finir → fini : ils ont fini.")
                .item("Ce matin, tu [as pris] le bus. (prendre)", 1).expl("prendre → pris : tu as pris.")
                .item("Hier, vous [avez fait] les courses. (faire)", 1).expl("faire → fait : vous avez fait.");
        new Ex(e, "Cours 16 : Le futur simple", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Le futur simple (un seul mot). Conjuguez le verbe entre parenthèses. Exemple : Demain, il parlera. (parler)")
                .item("Demain, je [travaillerai] le soir. (travailler)", 1).expl("Infinitif + -ai : je travaillerai.")
                .item("L'année prochaine, nous [parlerons] bien français. (parler)", 1).expl("Infinitif + -ons : nous parlerons.")
                .item("Dimanche, il [sera] à la maison. (être)", 1).expl("être est irrégulier : je serai, il sera.")
                .item("En mars, tu [auras] trente ans. (avoir)", 1).expl("avoir est irrégulier : j'aurai, tu auras.")
                .item("Cet été, ils [iront] à la mer. (aller)", 1).expl("aller est irrégulier : j'irai, ils iront.");

        // Cours 17
        String restauration = "Cours 17 : La restauration";
        new Ex(e, restauration, TypeExercice.IMAGE_NOM, Competence.VOCABULAIRE, "Au restaurant. Écrivez le nom avec son article (un, une, le, la, l').")
                .image(image("couteau"), "un couteau|le couteau").expl("On coupe la viande avec un couteau.")
                .image(image("cuillere"), "une cuillère|une cuiller|la cuillère|la cuiller").expl("On mange la soupe avec une cuillère.")
                .image(image("addition"), "l'addition|une addition|un ticket|le ticket|une facture|la facture|la note|une note").expl("À la fin du repas, le client demande l'addition.");
        new Ex(e, restauration, TypeExercice.QCM, Competence.VOCABULAIRE, "Au restaurant. Choisissez la bonne réponse.")
                .qcm("Des clients arrivent. Le serveur dit :", "* Bonjour, vous avez réservé ?\nVous voulez l'addition ?\nAu revoir, bonne journée !").expl("On accueille les clients et on demande s'ils ont une réservation.")
                .qcm("Le serveur prend la commande poliment :", "* Vous avez choisi ?\nTu veux quoi ?\nMangez !").expl("Avec les clients, on utilise « vous ».")
                .qcm("Le client dit : « Mon plat est froid. » Le serveur répond :", "* Je suis désolé, je le rapporte en cuisine.\nBon appétit !\nC'est 15 euros.").expl("On s'excuse, puis on propose une solution.")
                .qcm("Pour la cuisson d'un steak, le client dit :", "* À point, s'il vous plaît.\nEn terrasse, s'il vous plaît.\nEn espèces, s'il vous plaît.").expl("Les cuissons : bleu, saignant, à point, bien cuit.");
        Ex dialogue = new Ex(e, restauration, TypeExercice.VRAI_FAUX, Competence.COMPREHENSION_ECRITE,
                "Lisez le dialogue au restaurant. Puis répondez : vrai ou faux ?");
        dialogue.ex.setSupport("""
                — Bonsoir, vous avez une table pour trois personnes ?
                — Oui, à côté de la fenêtre. Voici la carte.
                — Merci. Quel est le plat du jour ?
                — C'est le poulet avec du riz. Il n'y a plus de poisson ce soir.
                — Alors deux plats du jour et une salade, s'il vous plaît.
                — Et comme boisson ?
                — Une carafe d'eau. Nous ne buvons pas d'alcool.""");
        dialogue.reponse("Les clients sont trois.", "vrai", 1).expl("« Une table pour trois personnes. »")
                .reponse("Ils peuvent commander du poisson.", "faux", 1).expl("« Il n'y a plus de poisson ce soir. »")
                .reponse("Ils commandent trois plats du jour.", "faux", 1).expl("Ils commandent deux plats du jour et une salade.")
                .reponse("Ils boivent de l'eau.", "vrai", 1).expl("« Une carafe d'eau. »");

        // Compréhension générale
        Ex message = new Ex(e, "Compréhension d'un message", TypeExercice.QCM, Competence.COMPREHENSION_ECRITE,
                "Lisez le message. Puis choisissez la bonne réponse.");
        message.ex.setSupport("""
                Bonjour Nadia,
                Je ne peux pas venir au cours demain : mon fils est malade et nous allons chez le médecin à 10 heures.
                Est-ce que tu peux prendre les exercices pour moi ? Je passerai chez toi jeudi soir, après le travail.
                Merci beaucoup !
                Elena""");
        message.qcm("Qui écrit le message ?", "* Elena\nNadia\nle médecin").expl("La personne qui écrit signe à la fin : Elena.")
                .qcm("Pourquoi Elena ne vient-elle pas au cours ?", "* Son fils est malade.\nElle est malade.\nElle travaille.").expl("« Mon fils est malade. »")
                .qcm("Qu'est-ce que Nadia doit faire ?", "* prendre les exercices\naller chez le médecin\ngarder l'enfant").expl("« Est-ce que tu peux prendre les exercices pour moi ? »")
                .qcm("Quand Elena va-t-elle chez Nadia ?", "* jeudi soir\ndemain à 10 heures\njeudi matin").expl("« Je passerai chez toi jeudi soir. »");

        // Points pas encore vus en cours : ils servent à choisir la suite du programme
        new Ex(e, "Pas encore vu : articles et prépositions", TypeExercice.TEXTE_A_TROUS, Competence.GRAMMAIRE,
                "Pour aller plus loin. Complétez avec : au, chez, de la, du ou en.")
                .item("Le matin, je bois [du] café.", 1).expl("Quantité non comptée, masculin : du café.")
                .item("Je voudrais [de la] salade, s'il vous plaît.", 1).expl("Quantité non comptée, féminin : de la salade.")
                .item("J'habite [en] France.", 1).expl("Pays féminin : en France.")
                .item("Il est malade, il va [chez] le médecin.", 1).expl("chez + personne : chez le médecin.");
        new Ex(e, "Pas encore vu : questions, comparaison et pronoms compléments", TypeExercice.QCM, Competence.GRAMMAIRE,
                "Pour aller plus loin. Choisissez la bonne réponse.")
                .qcm("— ___ tu pars ? — Lundi matin.", "* Quand est-ce que\nOù est-ce que\nPourquoi est-ce que").expl("Lundi matin = un moment → quand.")
                .qcm("Le train est ___ rapide que le bus.", "* plus\ntrès\nbeaucoup").expl("Comparaison : plus… que.")
                .qcm("— Tu connais ce restaurant ? — Oui, je ___ connais.", "* le\nlui\nil").expl("« le » remplace « ce restaurant » : je le connais.")
                .qcm("Quand j'étais petit, je ___ à la campagne.", "* habitais\nhabiterai\nhabite").expl("Une situation dans le passé : l'imparfait, j'habitais.");

        // Production écrite, corrigée par le formateur
        new Ex(e, "Production écrite", TypeExercice.PRODUCTION_LIBRE, Competence.PRODUCTION_ECRITE,
                "Écrivez. Votre formateur corrigera ces deux textes.")
                .item("Présentez-vous en 5 phrases : votre nom ou un prénom inventé, votre pays, votre famille, votre travail, ce que vous aimez.", 5)
                .expl("Notation sur 5 : consigne respectée (1), phrases complètes (1), verbes (1), accords (1), vocabulaire et orthographe (1).")
                .item("Qu'est-ce que vous avez fait le week-end dernier ? Qu'est-ce que vous ferez le week-end prochain ? Écrivez 5 phrases.", 5)
                .expl("Notation sur 5 : consigne respectée (1), passé composé (1), futur (1), mots de temps (1), phrases compréhensibles (1).");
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
