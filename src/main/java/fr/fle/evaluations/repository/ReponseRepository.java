package fr.fle.evaluations.repository;

import fr.fle.evaluations.model.Item;
import fr.fle.evaluations.model.Reponse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReponseRepository extends JpaRepository<Reponse, Long> {
    List<Reponse> findByItemAndTentativeFinIsNotNull(Item item);
}
