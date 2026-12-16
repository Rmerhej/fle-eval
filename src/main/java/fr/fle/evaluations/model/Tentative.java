package fr.fle.evaluations.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Un passage d'une évaluation par un apprenant. */
@Entity
@Table(name = "tentative")
@Getter @Setter
public class Tentative {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Evaluation evaluation;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Utilisateur apprenant;

    @Column(nullable = false)
    private LocalDateTime debut;

    private LocalDateTime fin;

    private double score;
    private double scoreMax;

    /** Envoyée après la fin du temps imparti. */
    private boolean horsDelai;

    /** Contient des réponses en attente de correction manuelle. */
    private boolean correctionEnAttente;

    @OneToMany(mappedBy = "tentative", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Reponse> reponses = new ArrayList<>();

    public boolean isTerminee() { return fin != null; }

    public double getPourcentage() { return scoreMax == 0 ? 0 : 100.0 * score / scoreMax; }

    /** Note ramenée sur 20. */
    public double getNoteSur20() { return scoreMax == 0 ? 0 : 20.0 * score / scoreMax; }

    public long getDureeSecondes() {
        return fin == null ? 0 : Duration.between(debut, fin).toSeconds();
    }
}
