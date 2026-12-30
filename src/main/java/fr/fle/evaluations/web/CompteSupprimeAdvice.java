package fr.fle.evaluations.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/** Compte supprimé pendant que la personne est connectée : fermer sa session et revenir à la connexion. */
@ControllerAdvice
public class CompteSupprimeAdvice {
    @ExceptionHandler(CompteSupprimeException.class)
    public String deconnecter(HttpServletRequest requete, HttpServletResponse reponse) {
        new SecurityContextLogoutHandler().logout(requete, reponse, null);
        return "redirect:/login?termine";
    }
}
