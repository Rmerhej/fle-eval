package fr.fle.evaluations.security;

import fr.fle.evaluations.model.Utilisateur;
import fr.fle.evaluations.repository.UtilisateurRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * À chaque page : ferme la session d'un compte supprimé, désactivé ou renommé, et envoie vers la page
 * « Mot de passe » tant que le mot de passe provisoire n'a pas été changé.
 */
@Configuration
@RequiredArgsConstructor
public class ControleCompte implements WebMvcConfigurer, HandlerInterceptor {
    private final UtilisateurRepository utilisateurs;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).excludePathPatterns(
                "/webjars/**", "/css/**", "/js/**", "/favicon.ico", "/login", "/error", "/confidentialite");
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse rep, Object handler) throws Exception {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || a instanceof AnonymousAuthenticationToken) return true;
        Utilisateur u = utilisateurs.findByIdentifiant(a.getName()).filter(Utilisateur::isActif).orElse(null);
        if (u == null) {
            if (req.getSession(false) != null) req.getSession(false).invalidate();
            SecurityContextHolder.clearContext();
            rep.sendRedirect(req.getContextPath() + "/login?deconnecte");
            return false;
        }
        if (u.isMotDePasseAChanger() && !req.getServletPath().equals("/mot-de-passe")) {
            rep.sendRedirect(req.getContextPath() + "/mot-de-passe");
            return false;
        }
        return true;
    }
}
