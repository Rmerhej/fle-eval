package fr.fle.evaluations.repository;

import fr.fle.evaluations.model.Evaluation;
import fr.fle.evaluations.model.Tentative;
import fr.fle.evaluations.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TentativeRepository extends JpaRepository<Tentative, Long> {
    List<Tentative> findByApprenantOrderByDebutDesc(Utilisateur apprenant);
    List<Tentative> findByEvaluationOrderByDebutDesc(Evaluation evaluation);
    long countByEvaluationAndApprenantAndFinIsNotNull(Evaluation evaluation, Utilisateur apprenant);
    Optional<Tentative> findFirstByEvaluationAndApprenantAndFinIsNull(Evaluation evaluation, Utilisateur apprenant);
    long countByEvaluation(Evaluation evaluation);

    @Query("select t from Tentative t where t.correctionEnAttente = true and t.fin is not null order by t.fin")
    List<Tentative> findEnAttente();
}
