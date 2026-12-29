package fr.fle.evaluations.web;

import fr.fle.evaluations.model.Utilisateur;
import fr.fle.evaluations.repository.UtilisateurRepository;
import fr.fle.evaluations.service.MotsDePasse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Changement de mot de passe et page d'information sur les données. */
@Controller
@RequiredArgsConstructor
public class CompteController {
    private final UtilisateurCourant courant;
    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder encoder;

    @Value("${app.confidentialite.responsable:}") private String responsable;
    @Value("${app.confidentialite.contact:}") private String contact;
    @Value("${app.confidentialite.duree:}") private String duree;
    @Value("${app.confidentialite.base-legale:}") private String baseLegale;

    @GetMapping("/confidentialite")
    public String confidentialite(Model model) {
        model.addAttribute("responsable", responsable);
        model.addAttribute("contact", contact);
        model.addAttribute("duree", duree);
        model.addAttribute("baseLegale", baseLegale);
        return "confidentialite";
    }

    @GetMapping("/mot-de-passe")
    public String formulaire(Model model) {
        model.addAttribute("obligatoire", courant.get().isMotDePasseAChanger());
        return "mot-de-passe";
    }

    @PostMapping("/mot-de-passe")
    public String changer(@RequestParam String actuel, @RequestParam String nouveau,
                          @RequestParam String confirmation, RedirectAttributes ra) {
        Utilisateur u = courant.get();
        String erreur = !encoder.matches(actuel, u.getMotDePasse()) ? "Le mot de passe actuel est faux."
                : !nouveau.equals(confirmation) ? "Les deux nouveaux mots de passe sont différents."
                : nouveau.equals(actuel) ? "Choisissez un mot de passe différent de l'ancien."
                : !MotsDePasse.assezSolide(nouveau) ? "Mot de passe trop simple : 8 caractères minimum, avec des minuscules, des majuscules et des chiffres."
                : null;
        if (erreur != null) {
            ra.addFlashAttribute("erreur", erreur);
            return "redirect:/mot-de-passe";
        }
        u.setMotDePasse(encoder.encode(nouveau));
        u.setMotDePasseProvisoire(false);
        utilisateurs.save(u);
        ra.addFlashAttribute("succes", "Mot de passe changé.");
        return u.getRole() == fr.fle.evaluations.model.Role.ADMIN ? "redirect:/admin" : "redirect:/apprenant";
    }
}
