package fr.fle.evaluations.model;

/** Niveaux du Cadre européen commun de référence (CECRL). */
public enum Niveau { A1_1, A1, A2, B1, B2, C1, C2;
    public String getLibelle() { return this == A1_1 ? "A1.1" : name(); }
}
