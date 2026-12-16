package fr.fle.evaluations.repository;

import fr.fle.evaluations.model.Exercice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExerciceRepository extends JpaRepository<Exercice, Long> {
}
