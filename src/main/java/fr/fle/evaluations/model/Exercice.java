package fr.fle.evaluations.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exercice")
@Getter @Setter
public class Exercice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Evaluation evaluation;

    private int ordre;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private TypeExercice type;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 30)
    private Competence competence;

    @Column(nullable = false, length = 500)
    private String consigne;

    /** Texte support (document de compréhension écrite, exemple…). */
    @Column(columnDefinition = "TEXT")
    private String support;

    /** Fichier audio support (compréhension orale, dictée d'un seul tenant). */
    private String audio;

    /** Nombre maximal d'écoutes de chaque audio (null = illimité). */
    private Integer ecoutesMax;

    @OneToMany(mappedBy = "exercice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC, id ASC")
    private List<Item> items = new ArrayList<>();

    public double getPointsMax() {
        return items.stream().mapToDouble(Item::getPoints).sum();
    }
}
