package fr.fle.evaluations.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "utilisateur")
@Getter @Setter
public class Utilisateur {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String identifiant;

    @Column(nullable = false)
    private String motDePasse;

    @Column(nullable = false, length = 80)
    private String prenom;

    @Column(nullable = false, length = 80)
    private String nom;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Role role = Role.APPRENANT;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10)
    private Niveau niveau;

    /** Groupe / classe, texte libre (ex. « A2 lundi soir »). */
    @Column(length = 80)
    private String groupe;

    /** Code de la séance pour un compte à pseudo (vide = compte habituel). */
    @Column(length = 40)
    private String seance;

    private boolean actif = true;

    private LocalDateTime creeLe = LocalDateTime.now();

    public String getNomComplet() { return (prenom + " " + nom).trim(); }
}
