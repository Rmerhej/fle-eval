package fr.fle.evaluations.repository;

import fr.fle.evaluations.model.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    List<Evaluation> findAllByOrderByCreeLeDesc();
    List<Evaluation> findByPublieeTrueOrderByCreeLeDesc();
}
