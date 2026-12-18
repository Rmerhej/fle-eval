package fr.fle.evaluations.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "evaluation")
@Getter @Setter
public class Evaluation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10)
    private Niveau niveau;

    /** Durée maximale en minutes (null = illimitée). */
    private Integer dureeMinutes;

    /** Nombre de passages autorisés par apprenant. */
    private int tentativesMax = 1;

    private boolean publiee = false;

    /** Montrer la correction détaillée à l'apprenant après envoi. */
    private boolean afficherCorrection = true;

    /** Ancienne option : l'entraînement est désormais proposé pour toutes les évaluations. Colonne gardée pour la base existante. */
    private boolean entrainementAutorise = true;

    /** Erreur d'accent seulement = moitié des points au lieu de zéro. */
    private boolean toleranceAccents = true;

    private LocalDateTime ouverture;
    private LocalDateTime fermeture;

    /** Restreindre à un groupe (vide = tous les apprenants). */
    @Column(length = 80)
    private String groupe;

    private LocalDateTime creeLe = LocalDateTime.now();

    @OneToMany(mappedBy = "evaluation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC, id ASC")
    private List<Exercice> exercices = new ArrayList<>();

    public double getPointsMax() {
        return exercices.stream().mapToDouble(Exercice::getPointsMax).sum();
    }

    public boolean estOuverte(LocalDateTime maintenant) {
        return publiee
                && (ouverture == null || !maintenant.isBefore(ouverture))
                && (fermeture == null || !maintenant.isAfter(fermeture));
    }
}
