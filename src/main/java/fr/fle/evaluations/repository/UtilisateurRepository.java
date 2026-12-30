package fr.fle.evaluations.repository;

import fr.fle.evaluations.model.Role;
import fr.fle.evaluations.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByIdentifiant(String identifiant);
    boolean existsByIdentifiant(String identifiant);
    boolean existsByRole(Role role);
    List<Utilisateur> findByRoleOrderByNomAscPrenomAsc(Role role);
    List<Utilisateur> findByRoleAndSeanceIsNotNullOrderByIdDesc(Role role);
    List<Utilisateur> findByRoleAndSeanceOrderByIdAsc(Role role, String seance);
}
