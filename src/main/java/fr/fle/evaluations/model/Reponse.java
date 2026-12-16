package fr.fle.evaluations.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "reponse")
@Getter @Setter
public class Reponse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Tentative tentative;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Item item;

    /** Réponse saisie (pour les textes à trous : un trou par ligne). */
    @Column(columnDefinition = "TEXT")
    private String valeur;

    private double points;
    private double pointsMax;

    /** Explication de la correction, montrée à l'apprenant (HTML échappé à l'affichage). */
    @Column(columnDefinition = "TEXT")
    private String correction;

    private boolean enAttente;

    @Column(columnDefinition = "TEXT")
    private String commentaireFormateur;

    public boolean isJuste() { return !enAttente && pointsMax > 0 && points >= pointsMax - 1e-9; }
    public boolean isPartiel() { return !enAttente && points > 0 && !isJuste(); }
}
