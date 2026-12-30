package fr.fle.evaluations.web;

import fr.fle.evaluations.model.Utilisateur;
import fr.fle.evaluations.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UtilisateurCourant {
    private final UtilisateurRepository utilisateurs;

    public Utilisateur get() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return utilisateurs.findByIdentifiant(a.getName()).orElseThrow(CompteSupprimeException::new);
    }
}
