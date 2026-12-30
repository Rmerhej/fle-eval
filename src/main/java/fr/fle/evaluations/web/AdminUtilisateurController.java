package fr.fle.evaluations.web;

import fr.fle.evaluations.model.Niveau;
import fr.fle.evaluations.model.Role;
import fr.fle.evaluations.model.Tentative;
import fr.fle.evaluations.model.Utilisateur;
import fr.fle.evaluations.repository.TentativeRepository;
import fr.fle.evaluations.repository.UtilisateurRepository;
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
    private final fr.fle.evaluations.service.BilanService bilans;
    private final fr.fle.evaluations.service.GenerateurMotDePasse motsDePasse;
    private final fr.fle.evaluations.service.SeanceService seances;

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("apprenants", utilisateurs.findByRoleOrderByNomAscPrenomAsc(Role.APPRENANT));
        model.addAttribute("niveaux", Niveau.values());
        model.addAttribute("seances", seances.ouvertes());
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

    @PostMapping("/creer")
    public String creer(@RequestParam String prenom, @RequestParam String nom,
                        @RequestParam(required = false) String identifiant,
                        @RequestParam(required = false) String motDePasse,
                        @RequestParam(required = false) Niveau niveau,
                        @RequestParam(required = false) String groupe,
                        RedirectAttributes ra) {
        try {
            String mdp = motDePasse == null || motDePasse.isBlank() ? motsDePasse.generer() : motDePasse;
            Utilisateur u = creerApprenant(prenom, nom, identifiant, mdp, niveau, groupe);
            ra.addFlashAttribute("succes", "Apprenant créé. Identifiant : " + u.getIdentifiant() + " — mot de passe : " + mdp);
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/apprenants";
    }

    /** Import en masse : une ligne par apprenant « prénom;nom[;identifiant[;mot de passe[;groupe]]] ». */
    @PostMapping("/importer")
    @Transactional
    public String importer(@RequestParam String lignes, @RequestParam(required = false) Niveau niveau, Model model) {
        List<String[]> crees = new ArrayList<>();
        List<String> erreurs = new ArrayList<>();
        for (String ligne : lignes.split("\\R")) {
            if (ligne.isBlank()) continue;
            String[] c = ligne.split("[;\\t]", -1);
            try {
                if (c.length < 2) throw new IllegalArgumentException("il faut au moins prénom;nom");
                String mdp = c.length > 3 && !c[3].isBlank() ? c[3].trim() : motsDePasse.generer();
                Utilisateur u = creerApprenant(c[0], c[1], c.length > 2 ? c[2] : null, mdp, niveau, c.length > 4 ? c[4] : null);
                crees.add(new String[]{u.getNomComplet(), u.getIdentifiant(), mdp});
            } catch (IllegalArgumentException e) {
                erreurs.add(ligne + " → " + e.getMessage());
            }
        }
        model.addAttribute("crees", crees);
        model.addAttribute("erreurs", erreurs);
        return "admin/import-resultat";
    }

    @PostMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, @RequestParam(defaultValue = "") String prenom,
                           @RequestParam(defaultValue = "") String nom,
                           @RequestParam(required = false) Niveau niveau, @RequestParam(required = false) String groupe,
                           @RequestParam(defaultValue = "false") boolean actif, RedirectAttributes ra) {
        Utilisateur u = trouver(id);
        if (u.getSeance() == null) { // un compte de séance garde son pseudo
            if (prenom.isBlank() || nom.isBlank()) {
                ra.addFlashAttribute("erreur", "Prénom et nom obligatoires.");
                return "redirect:/admin/apprenants/" + id;
            }
            u.setPrenom(prenom.trim());
            u.setNom(nom.trim());
        }
        u.setNiveau(niveau);
        u.setGroupe(groupe == null || groupe.isBlank() ? null : groupe.trim());
        u.setActif(actif);
        utilisateurs.save(u);
        ra.addFlashAttribute("succes", "Fiche mise à jour.");
        return "redirect:/admin/apprenants/" + id;
    }

    @PostMapping("/{id}/mot-de-passe")
    public String reinitialiser(@PathVariable Long id, RedirectAttributes ra) {
        Utilisateur u = trouver(id);
        String mdp = motsDePasse.generer();
        u.setMotDePasse(encoder.encode(mdp));
        utilisateurs.save(u);
        ra.addFlashAttribute("succes", "Nouveau mot de passe pour " + u.getIdentifiant() + " : " + mdp);
        return "redirect:/admin/apprenants/" + id;
    }

    /** Supprime définitivement un apprenant (jamais un administrateur) et toutes ses copies. */
    @PostMapping("/{id}/supprimer")
    @Transactional
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        Utilisateur u = trouver(id);
        List<Tentative> copies = tentatives.findByApprenantOrderByDebutDesc(u);
        tentatives.deleteAll(copies);
        utilisateurs.delete(u);
        ra.addFlashAttribute("succes", "Compte supprimé, avec " + copies.size() + " copie(s).");
        return "redirect:/admin/apprenants";
    }

    private Utilisateur creerApprenant(String prenom, String nom, String identifiant, String mdp, Niveau niveau, String groupe) {
        prenom = prenom == null ? "" : prenom.trim();
        nom = nom == null ? "" : nom.trim();
        if (prenom.isEmpty() || nom.isEmpty()) throw new IllegalArgumentException("prénom et nom obligatoires");
        String id = identifiant == null || identifiant.isBlank() ? identifiantLibre(prenom, nom) : identifiant.trim().toLowerCase();
        if (utilisateurs.existsByIdentifiant(id)) throw new IllegalArgumentException("l'identifiant « " + id + " » existe déjà");
        if (mdp.length() < 6) throw new IllegalArgumentException("mot de passe trop court (6 caractères minimum)");
        Utilisateur u = new Utilisateur();
        u.setPrenom(prenom);
        u.setNom(nom);
        u.setIdentifiant(id);
        u.setMotDePasse(encoder.encode(mdp));
        u.setRole(Role.APPRENANT);
        u.setNiveau(niveau);
        u.setGroupe(groupe == null || groupe.isBlank() ? null : groupe.trim());
        return utilisateurs.save(u);
    }

    /** prenom.nom sans accents, suffixé si déjà pris. */
    private String identifiantLibre(String prenom, String nom) {
        String base = fr.fle.evaluations.service.Texte.sansAccents((prenom + "." + nom).toLowerCase())
                .replaceAll("[^a-z0-9.]", "");
        String id = base;
        for (int i = 2; utilisateurs.existsByIdentifiant(id); i++) id = base + i;
        return id;
    }

    private Utilisateur trouver(Long id) {
        return utilisateurs.findById(id).filter(u -> u.getRole() == Role.APPRENANT).orElseThrow(NonTrouveException::new);
    }
}
