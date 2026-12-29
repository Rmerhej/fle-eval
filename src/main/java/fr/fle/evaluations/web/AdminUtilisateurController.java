package fr.fle.evaluations.web;

import fr.fle.evaluations.model.Niveau;
import fr.fle.evaluations.model.Role;
import fr.fle.evaluations.model.Tentative;
import fr.fle.evaluations.model.Utilisateur;
import fr.fle.evaluations.repository.TentativeRepository;
import fr.fle.evaluations.repository.UtilisateurRepository;
import fr.fle.evaluations.service.BilanService;
import fr.fle.evaluations.service.BlocageConnexion;
import fr.fle.evaluations.service.MotsDePasse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin/apprenants")
@RequiredArgsConstructor
public class AdminUtilisateurController {

    private final UtilisateurRepository utilisateurs;
    private final TentativeRepository tentatives;
    private final PasswordEncoder encoder;
    private final BilanService bilans;
    private final BlocageConnexion blocage;

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("apprenants", utilisateurs.findByRoleOrderByNomAscPrenomAsc(Role.APPRENANT));
        model.addAttribute("niveaux", Niveau.values());
        return "admin/apprenants";
    }

    @GetMapping("/{id}")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public String fiche(@PathVariable Long id, Model model) {
        Utilisateur u = trouver(id);
        model.addAttribute("apprenant", u);
        model.addAttribute("tentatives", tentatives.findByApprenantOrderByDebutDesc(u));
        model.addAttribute("bilan", bilans.bilan(u));
        model.addAttribute("niveaux", Niveau.values());
        return "admin/apprenant";
    }

    /** Crée des comptes sous un code, sans nom : la liste code ↔ personne reste chez le formateur. */
    @PostMapping("/creer")
    @Transactional
    public String creer(@RequestParam(defaultValue = "1") int nombre, @RequestParam(required = false) Niveau niveau,
                        @RequestParam(required = false) String groupe, Model model) {
        List<String[]> crees = new ArrayList<>();
        for (int i = 0; i < Math.clamp(nombre, 1, 50); i++) {
            String mdp = MotsDePasse.provisoire();
            Utilisateur u = new Utilisateur();
            attribuerCode(u);
            u.setMotDePasse(encoder.encode(mdp));
            u.setMotDePasseProvisoire(true);
            u.setRole(Role.APPRENANT);
            u.setNiveau(niveau);
            u.setGroupe(vide(groupe));
            utilisateurs.save(u);
            crees.add(new String[]{u.getIdentifiant(), mdp});
        }
        model.addAttribute("crees", crees);
        return "admin/comptes-crees";
    }

    /** Remplace définitivement le nom et l'identifiant d'un ancien compte par un code. Notes et copies sont gardées. */
    @PostMapping("/{id}/remplacer-nom")
    @Transactional
    public String remplacerNom(@PathVariable Long id, RedirectAttributes ra) {
        Utilisateur u = trouver(id);
        if (!u.isSousCode()) {
            attribuerCode(u);
            ra.addFlashAttribute("succes", "Nom effacé. Nouvel identifiant : " + u.getIdentifiant()
                    + " (le mot de passe ne change pas). Notez-le sur votre liste, hors de l'application.");
        }
        return "redirect:/admin/apprenants/" + id;
    }

    /** Supprime le compte et toutes ses copies. */
    @PostMapping("/{id}/supprimer")
    @Transactional
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        Utilisateur u = trouver(id);
        List<Tentative> copies = tentatives.findByApprenantOrderByDebutDesc(u);
        tentatives.deleteAll(copies);
        utilisateurs.delete(u);
        blocage.debloquer(u);
        ra.addFlashAttribute("succes", "Compte supprimé, avec " + copies.size() + " copie(s).");
        return "redirect:/admin/apprenants";
    }

    @PostMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, @RequestParam(required = false) String prenom, @RequestParam(required = false) String nom,
                           @RequestParam(required = false) Niveau niveau, @RequestParam(required = false) String groupe,
                           @RequestParam(defaultValue = "false") boolean actif, RedirectAttributes ra) {
        Utilisateur u = trouver(id);
        // Un compte sous code ne reçoit jamais de nom.
        if (!u.isSousCode() && vide(prenom) != null && vide(nom) != null) {
            u.setPrenom(prenom.trim());
            u.setNom(nom.trim());
        }
        u.setNiveau(niveau);
        u.setGroupe(vide(groupe));
        u.setActif(actif);
        utilisateurs.save(u);
        ra.addFlashAttribute("succes", "Fiche mise à jour.");
        return "redirect:/admin/apprenants/" + id;
    }

    @PostMapping("/{id}/mot-de-passe")
    public String reinitialiser(@PathVariable Long id, RedirectAttributes ra) {
        Utilisateur u = trouver(id);
        String mdp = MotsDePasse.provisoire();
        u.setMotDePasse(encoder.encode(mdp));
        u.setMotDePasseProvisoire(true);
        blocage.debloquer(u);
        utilisateurs.save(u);
        ra.addFlashAttribute("succes", "Nouveau mot de passe pour " + u.getIdentifiant() + " : " + mdp);
        return "redirect:/admin/apprenants/" + id;
    }

    private void attribuerCode(Utilisateur u) {
        String code;
        do code = MotsDePasse.code(); while (utilisateurs.existsByIdentifiant(code));
        u.setIdentifiant(code);
        u.setPrenom("");
        u.setNom(code);
    }

    private static String vide(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private Utilisateur trouver(Long id) {
        return utilisateurs.findById(id).filter(u -> u.getRole() == Role.APPRENANT).orElseThrow(NonTrouveException::new);
    }
}
