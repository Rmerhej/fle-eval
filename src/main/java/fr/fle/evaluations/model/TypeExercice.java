package fr.fle.evaluations.model;

/**
 * Types d'exercices. La façon de saisir chaque item est décrite dans {@link #aide}.
 */
public enum TypeExercice {
    TEXTE_A_TROUS("Texte à trous",
            "Énoncé : la phrase, avec chaque trou entre crochets. Plusieurs réponses acceptées séparées par |. "
                    + "Ex. : Hier, je [suis] allé au marché et j'[ai acheté|ai pris] des pommes."),
    DICTEE("Dictée audio",
            "Audio de l'item (ou de l'exercice) + Réponse attendue : la transcription exacte. "
                    + "La note est calculée mot à mot."),
    QCM("QCM",
            "Énoncé : la question. Options : une par ligne, précédée de * si elle est correcte "
                    + "(plusieurs * = plusieurs bonnes réponses)."),
    VRAI_FAUX("Vrai / Faux",
            "Énoncé : l'affirmation. Réponse attendue : vrai ou faux."),
    REPONSE_COURTE("Réponse courte",
            "Énoncé : la question. Réponse attendue : réponses acceptées séparées par |. Ex. : sommes|nous sommes"),
    REMETTRE_EN_ORDRE("Remettre dans l'ordre",
            "Réponse attendue : la phrase correcte. Les mots seront présentés mélangés à l'apprenant."),
    IMAGE_NOM("Image → écrire le nom",
            "Image : la photo ou le dessin à nommer (png, jpg, webp, gif). Réponse attendue : réponses acceptées "
                    + "séparées par |. Ex. : une pomme|la pomme. Énoncé (optionnel) : une indication."),
    ASSOCIATION("Association",
            "Énoncé : l'élément de gauche. Réponse attendue : l'élément de droite à associer. "
                    + "L'apprenant choisit parmi toutes les réponses de l'exercice."),
    PRODUCTION_LIBRE("Production écrite libre",
            "Énoncé : le sujet. Correction manuelle par le formateur (0 point tant que non corrigé).");

    private final String libelle;
    private final String aide;

    TypeExercice(String libelle, String aide) {
        this.libelle = libelle;
        this.aide = aide;
    }

    public String getLibelle() { return libelle; }
    public String getAide() { return aide; }
    public boolean isCorrectionManuelle() { return this == PRODUCTION_LIBRE; }
}
