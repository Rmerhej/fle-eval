package fr.fle.evaluations.repository;

import fr.fle.evaluations.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemRepository extends JpaRepository<Item, Long> {
}
