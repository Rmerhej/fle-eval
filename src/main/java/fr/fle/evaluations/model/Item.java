package fr.fle.evaluations.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.Arrays;
import java.util.List;

/** Une question / phrase d'un exercice. Son interprétation dépend du type de l'exercice. */
@Entity
@Table(name = "item")
@Getter @Setter
public class Item {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Exercice exercice;

    private int ordre;

    @Column(columnDefinition = "TEXT")
    private String enonce;

    /** QCM : une option par ligne, préfixée par * si correcte. */
    @Column(columnDefinition = "TEXT")
    private String options;

    @Column(columnDefinition = "TEXT")
    private String reponseAttendue;

    /** Audio propre à l'item (dictée phrase par phrase). */
    private String audio;

    /** Explication pédagogique montrée avec la correction (règle, astuce, traduction…). */
    @Column(columnDefinition = "TEXT")
    private String explication;

    /** Image de l'item (exercice « image → écrire le nom »). */
    private String image;

    private double points = 1;

    /** Options affichées à l'apprenant (sans les marqueurs *). */
    public List<String> getOptionsAffichees() {
        return lignesOptions().stream().map(l -> l.startsWith("*") ? l.substring(1).trim() : l).toList();
    }

    /** QCM à plusieurs bonnes réponses (cases à cocher). */
    public boolean isChoixMultiple() {
        return lignesOptions().stream().filter(l -> l.startsWith("*")).count() > 1;
    }

    public List<String> lignesOptions() {
        if (options == null || options.isBlank()) return List.of();
        return Arrays.stream(options.split("\\R")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
