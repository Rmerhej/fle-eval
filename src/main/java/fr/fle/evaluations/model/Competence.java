package fr.fle.evaluations.model;

public enum Competence {
    COMPREHENSION_ORALE("Compréhension orale"),
    COMPREHENSION_ECRITE("Compréhension écrite"),
    PRODUCTION_ECRITE("Production écrite"),
    GRAMMAIRE("Grammaire"),
    VOCABULAIRE("Vocabulaire"),
    ORTHOGRAPHE("Orthographe");

    private final String libelle;
    Competence(String libelle) { this.libelle = libelle; }
    public String getLibelle() { return libelle; }
}
