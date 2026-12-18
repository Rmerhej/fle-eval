package fr.fle.evaluations.web;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.EvaluationRepository;
import fr.fle.evaluations.repository.TentativeRepository;
import fr.fle.evaluations.service.TentativeService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.*;

@Controller
@RequestMapping("/apprenant")
@RequiredArgsConstructor
public class ApprenantController {

    private final EvaluationRepository evaluations;
    private final TentativeRepository tentatives;
    private final TentativeService service;
    private final UtilisateurCourant courant;
    private final fr.fle.evaluations.service.CorrectionService correction;
    private final fr.fle.evaluations.service.BilanService bilans;

    @GetMapping("/bilan")
    @Transactional(readOnly = true)
    public String bilan(Model model) {
        Utilisateur moi = courant.get();
        model.addAttribute("bilan", bilans.bilan(moi));
        model.addAttribute("apprenant", moi);
        return "apprenant/bilan";
    }

    /** Ligne du tableau de bord apprenant. */
    public record Disponible(Evaluation evaluation, long restantes, boolean enCours, boolean entrainement) {}

    @GetMapping
    @Transactional(readOnly = true)
    public String accueil(Model model) {
        Utilisateur moi = courant.get();
        LocalDateTime maintenant = LocalDateTime.now();
        List<Disponible> dispo = new ArrayList<>();
        for (Evaluation e : evaluations.findByPublieeTrueOrderByCreeLeDesc()) {
            if (!service.estAccessible(e, moi, maintenant)) continue;
            boolean enCours = tentatives.findFirstByEvaluationAndApprenantAndFinIsNull(e, moi).isPresent();
            long restantes = service.tentativesRestantes(e, moi);
            if (restantes > 0 || enCours || e.isEntrainementAutorise())
                dispo.add(new Disponible(e, restantes, enCours, e.isEntrainementAutorise()));
        }
        model.addAttribute("disponibles", dispo);
        model.addAttribute("mesTentatives", tentatives.findByApprenantOrderByDebutDesc(moi).stream().filter(Tentative::isTerminee).toList());
        model.addAttribute("moi", moi);
        return "apprenant/accueil";
    }

    @PostMapping("/evaluations/{id}/commencer")
    public String commencer(@PathVariable Long id, RedirectAttributes ra) {
        Evaluation e = evaluations.findById(id).orElseThrow(NonTrouveException::new);
        try {
            Tentative t = service.demarrer(e, courant.get());
            return "redirect:/apprenant/tentatives/" + t.getId();
        } catch (IllegalStateException ex) {
            ra.addFlashAttribute("erreur", ex.getMessage());
            return "redirect:/apprenant";
        }
    }

    /** Mode entraînement : mêmes questions, vérifiées une par une, rien n'est enregistré. */
    @GetMapping("/evaluations/{id}/entrainement")
    @Transactional(readOnly = true)
    public String entrainement(@PathVariable Long id, Model model) {
        Evaluation e = evaluationEntrainement(id);
        model.addAttribute("evaluation", e);
        model.addAttribute("entrainement", true);
        return "apprenant/passer";
    }

    @PostMapping("/evaluations/{id}/entrainement/{itemId}")
    @ResponseBody
    @Transactional(readOnly = true)
    public Map<String, Object> verifier(@PathVariable Long id, @PathVariable Long itemId, HttpServletRequest requete) {
        Evaluation e = evaluationEntrainement(id);
        for (Exercice ex : e.getExercices()) {
            for (Item item : ex.getItems()) {
                if (!item.getId().equals(itemId)) continue;
                var r = correction.corriger(item, ex.getType(), lireValeurs(requete).getOrDefault(itemId, List.of()),
                        e.isToleranceAccents());
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("points", r.points());
                m.put("pointsMax", r.pointsMax());
                m.put("enAttente", r.enAttente());
                m.put("correction", r.correction());
                m.put("explication", item.getExplication());
                return m;
            }
        }
        throw new NonTrouveException();
    }

    private Evaluation evaluationEntrainement(Long id) {
        Evaluation e = evaluations.findById(id).orElseThrow(NonTrouveException::new);
        if (!e.isEntrainementAutorise() || !service.estAccessible(e, courant.get(), LocalDateTime.now()))
            throw new NonTrouveException();
        return e;
    }

    @GetMapping("/tentatives/{id}")
    @Transactional(readOnly = true)
    public String passer(@PathVariable Long id, Model model) {
        Tentative t = maTentative(id);
        if (t.isTerminee()) return "redirect:/apprenant/tentatives/" + id + "/resultat";
        model.addAttribute("tentative", t);
        model.addAttribute("evaluation", t.getEvaluation());
        model.addAttribute("secondesRestantes", service.secondesRestantes(t));
        return "apprenant/passer";
    }

    @PostMapping("/tentatives/{id}")
    public String soumettre(@PathVariable Long id, HttpServletRequest requete) {
        Tentative t = maTentative(id);
        Map<Long, List<String>> valeurs = lireValeurs(requete);
        service.soumettre(t, valeurs);
        return "redirect:/apprenant/tentatives/" + id + "/resultat";
    }

    @GetMapping("/tentatives/{id}/resultat")
    @Transactional(readOnly = true)
    public String resultat(@PathVariable Long id, Model model) {
        Tentative t = maTentative(id);
        if (!t.isTerminee()) return "redirect:/apprenant/tentatives/" + id;
        model.addAttribute("tentative", t);
        model.addAttribute("evaluation", t.getEvaluation());
        model.addAttribute("parCompetence", AdminResultatController.parCompetence(t));
        model.addAttribute("admin", false);
        return "apprenant/resultat";
    }

    /** Lit les champs r_<item> (valeur simple ou multiple) et r_<item>_<n> (n-ième trou). */
    static Map<Long, List<String>> lireValeurs(HttpServletRequest requete) {
        Map<Long, List<String>> valeurs = new HashMap<>();
        new TreeMap<>(requete.getParameterMap()).forEach((nom, vals) -> {
            if (!nom.startsWith("r_")) return;
            String[] p = nom.substring(2).split("_");
            try {
                long itemId = Long.parseLong(p[0]);
                List<String> l = valeurs.computeIfAbsent(itemId, k -> new ArrayList<>());
                if (p.length == 1) {
                    l.addAll(Arrays.asList(vals));
                } else {
                    int idx = Integer.parseInt(p[1]);
                    if (idx < 0 || idx > 50) return;
                    while (l.size() <= idx) l.add("");
                    l.set(idx, vals.length > 0 ? vals[0] : "");
                }
            } catch (NumberFormatException ignored) { }
        });
        return valeurs;
    }

    private Tentative maTentative(Long id) {
        Utilisateur moi = courant.get();
        return tentatives.findById(id).filter(t -> t.getApprenant().getId().equals(moi.getId()))
                .orElseThrow(NonTrouveException::new);
    }
}
