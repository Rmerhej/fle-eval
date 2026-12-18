package fr.fle.evaluations.web;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.EvaluationRepository;
import fr.fle.evaluations.repository.TentativeRepository;
import fr.fle.evaluations.repository.UtilisateurRepository;
import fr.fle.evaluations.service.ModelesEvaluations;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminEvaluationController {

    private final EvaluationRepository evaluations;
    private final TentativeRepository tentatives;
    private final UtilisateurRepository utilisateurs;
    private final ModelesEvaluations modeles;

    @GetMapping
    public String tableauDeBord(Model model) {
        var liste = evaluations.findAllByOrderByCreeLeDesc();
        Map<Long, Long> nbTentatives = new HashMap<>();
        liste.forEach(e -> nbTentatives.put(e.getId(), tentatives.countByEvaluation(e)));
        model.addAttribute("evaluations", liste);
        model.addAttribute("nbTentatives", nbTentatives);
        model.addAttribute("aCorriger", tentatives.findEnAttente());
        model.addAttribute("modeles", modeles.catalogue());
        model.addAttribute("nbApprenants", utilisateurs.findByRoleOrderByNomAscPrenomAsc(Role.APPRENANT).size());
        return "admin/tableau-de-bord";
    }

    /** Ajoute une évaluation prête à l'emploi, en brouillon. */
    @PostMapping("/modeles/{code}")
    public String depuisModele(@PathVariable String code, RedirectAttributes ra) {
        try {
            Evaluation e = modeles.creer(code);
            ra.addFlashAttribute("succes", "Évaluation ajoutée en brouillon : relisez-la (bouton Aperçu), puis publiez-la.");
            return "redirect:/admin/evaluations/" + e.getId();
        } catch (IllegalArgumentException ex) {
            throw new NonTrouveException();
        }
    }

    @GetMapping("/evaluations/nouvelle")
    public String nouvelle(Model model) {
        model.addAttribute("evaluation", new Evaluation());
        model.addAttribute("niveaux", Niveau.values());
        return "admin/evaluation-form";
    }

    @GetMapping("/evaluations/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model) {
        model.addAttribute("evaluation", trouver(id));
        model.addAttribute("niveaux", Niveau.values());
        return "admin/evaluation-form";
    }

    @PostMapping("/evaluations/enregistrer")
    public String enregistrer(@RequestParam(required = false) Long id,
                              @RequestParam String titre,
                              @RequestParam(required = false) String description,
                              @RequestParam(required = false) Niveau niveau,
                              @RequestParam(required = false) Integer dureeMinutes,
                              @RequestParam(defaultValue = "1") int tentativesMax,
                              @RequestParam(defaultValue = "false") boolean afficherCorrection,
                              @RequestParam(defaultValue = "false") boolean toleranceAccents,
                              @RequestParam(defaultValue = "false") boolean entrainementAutorise,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime ouverture,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime fermeture,
                              @RequestParam(required = false) String groupe,
                              RedirectAttributes ra) {
        Evaluation e = id == null ? new Evaluation() : trouver(id);
        e.setTitre(titre.trim());
        e.setDescription(description);
        e.setNiveau(niveau);
        e.setDureeMinutes(dureeMinutes != null && dureeMinutes > 0 ? dureeMinutes : null);
        e.setTentativesMax(Math.max(1, tentativesMax));
        e.setAfficherCorrection(afficherCorrection);
        e.setToleranceAccents(toleranceAccents);
        e.setEntrainementAutorise(entrainementAutorise);
        e.setOuverture(ouverture);
        e.setFermeture(fermeture);
        e.setGroupe(groupe == null || groupe.isBlank() ? null : groupe.trim());
        evaluations.save(e);
        ra.addFlashAttribute("succes", "Évaluation enregistrée.");
        return "redirect:/admin/evaluations/" + e.getId();
    }

    @GetMapping("/evaluations/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("evaluation", trouver(id));
        model.addAttribute("types", TypeExercice.values());
        model.addAttribute("nbTentatives", tentatives.countByEvaluation(trouver(id)));
        return "admin/evaluation";
    }

    @PostMapping("/evaluations/{id}/publier")
    public String publier(@PathVariable Long id, RedirectAttributes ra) {
        Evaluation e = trouver(id);
        if (!e.isPubliee() && e.getExercices().stream().allMatch(x -> x.getItems().isEmpty())) {
            ra.addFlashAttribute("erreur", "Ajoutez au moins une question avant de publier.");
        } else {
            e.setPubliee(!e.isPubliee());
            evaluations.save(e);
            ra.addFlashAttribute("succes", e.isPubliee() ? "Évaluation publiée : les apprenants peuvent la passer."
                    : "Évaluation retirée.");
        }
        return "redirect:/admin/evaluations/" + id;
    }

    /** Aperçu de l'évaluation telle que la voit l'apprenant (sans enregistrement). */
    @GetMapping("/evaluations/{id}/apercu")
    public String apercu(@PathVariable Long id, Model model) {
        model.addAttribute("evaluation", trouver(id));
        model.addAttribute("apercu", true);
        return "apprenant/passer";
    }

    @PostMapping("/evaluations/{id}/dupliquer")
    @Transactional
    public String dupliquer(@PathVariable Long id, RedirectAttributes ra) {
        Evaluation src = trouver(id);
        Evaluation copie = new Evaluation();
        copie.setTitre(src.getTitre() + " (copie)");
        copie.setDescription(src.getDescription());
        copie.setNiveau(src.getNiveau());
        copie.setDureeMinutes(src.getDureeMinutes());
        copie.setTentativesMax(src.getTentativesMax());
        copie.setAfficherCorrection(src.isAfficherCorrection());
        copie.setToleranceAccents(src.isToleranceAccents());
        copie.setEntrainementAutorise(src.isEntrainementAutorise());
        copie.setGroupe(src.getGroupe());
        for (Exercice ex : src.getExercices()) {
            Exercice nx = new Exercice();
            nx.setEvaluation(copie);
            nx.setOrdre(ex.getOrdre());
            nx.setType(ex.getType());
            nx.setCompetence(ex.getCompetence());
            nx.setNotion(ex.getNotion());
            nx.setConsigne(ex.getConsigne());
            nx.setSupport(ex.getSupport());
            nx.setAudio(ex.getAudio());
            nx.setEcoutesMax(ex.getEcoutesMax());
            for (Item it : ex.getItems()) {
                Item ni = new Item();
                ni.setExercice(nx);
                ni.setOrdre(it.getOrdre());
                ni.setEnonce(it.getEnonce());
                ni.setOptions(it.getOptions());
                ni.setReponseAttendue(it.getReponseAttendue());
                ni.setAudio(it.getAudio());
                ni.setImage(it.getImage());
                ni.setExplication(it.getExplication());
                ni.setPoints(it.getPoints());
                nx.getItems().add(ni);
            }
            copie.getExercices().add(nx);
        }
        evaluations.save(copie);
        ra.addFlashAttribute("succes", "Évaluation dupliquée (non publiée). Les fichiers audio sont partagés avec l'original.");
        return "redirect:/admin/evaluations/" + copie.getId();
    }

    @PostMapping("/evaluations/{id}/supprimer")
    @Transactional
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        Evaluation e = trouver(id);
        if (tentatives.countByEvaluation(e) > 0) {
            ra.addFlashAttribute("erreur", "Impossible de supprimer : des apprenants ont déjà passé cette évaluation. Retirez-la plutôt.");
            return "redirect:/admin/evaluations/" + id;
        }
        evaluations.delete(e);
        ra.addFlashAttribute("succes", "Évaluation supprimée.");
        return "redirect:/admin";
    }

    private Evaluation trouver(Long id) {
        return evaluations.findById(id).orElseThrow(NonTrouveException::new);
    }
}
