package fr.fle.evaluations.web;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.EvaluationRepository;
import fr.fle.evaluations.repository.ReponseRepository;
import fr.fle.evaluations.repository.TentativeRepository;
import fr.fle.evaluations.service.TentativeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminResultatController {

    private final EvaluationRepository evaluations;
    private final TentativeRepository tentatives;
    private final ReponseRepository reponses;
    private final TentativeService service;
    private final Vue vue;

    /** Statistiques d'un item : taux de réussite moyen. */
    public record StatItem(Exercice exercice, Item item, long nbReponses, double tauxReussite) {}

    @GetMapping("/evaluations/{id}/resultats")
    @Transactional(readOnly = true)
    public String resultats(@PathVariable Long id, Model model) {
        Evaluation e = evaluations.findById(id).orElseThrow(NonTrouveException::new);
        List<Tentative> liste = tentatives.findByEvaluationOrderByDebutDesc(e);
        List<StatItem> stats = new ArrayList<>();
        for (Exercice ex : e.getExercices()) {
            for (Item it : ex.getItems()) {
                List<Reponse> rs = reponses.findByItemAndTentativeFinIsNotNull(it).stream().filter(r -> !r.isEnAttente()).toList();
                double taux = rs.isEmpty() ? 0 : rs.stream().mapToDouble(r -> r.getPointsMax() == 0 ? 0 : r.getPoints() / r.getPointsMax()).average().orElse(0) * 100;
                stats.add(new StatItem(ex, it, rs.size(), taux));
            }
        }
        List<Tentative> terminees = liste.stream().filter(Tentative::isTerminee).toList();
        model.addAttribute("evaluation", e);
        model.addAttribute("tentatives", liste);
        model.addAttribute("stats", stats);
        model.addAttribute("moyenne", terminees.stream().mapToDouble(Tentative::getNoteSur20).average().orElse(0));
        model.addAttribute("nbTerminees", terminees.size());
        return "admin/resultats";
    }

    @GetMapping("/evaluations/{id}/resultats.csv")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportCsv(@PathVariable Long id) {
        Evaluation e = evaluations.findById(id).orElseThrow(NonTrouveException::new);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        StringBuilder sb = new StringBuilder("﻿"); // BOM pour Excel
        List<Competence> competences = e.getExercices().stream().map(Exercice::getCompetence).filter(Objects::nonNull).distinct().toList();
        sb.append("Nom;Prénom;Identifiant;Groupe;Début;Fin;Durée (min);Score;Score max;Note /20;Hors délai;À corriger");
        competences.forEach(c -> sb.append(";").append(c.getLibelle()).append(" (%)"));
        sb.append("\n");
        for (Tentative t : tentatives.findByEvaluationOrderByDebutDesc(e)) {
            if (!t.isTerminee()) continue;
            Utilisateur u = t.getApprenant();
            sb.append(csv(u.getNom())).append(';').append(csv(u.getPrenom())).append(';').append(csv(u.getIdentifiant())).append(';')
              .append(csv(u.getGroupe())).append(';').append(t.getDebut().format(f)).append(';').append(t.getFin().format(f)).append(';')
              .append(t.getDureeSecondes() / 60).append(';').append(vue.note(t.getScore())).append(';').append(vue.note(t.getScoreMax())).append(';')
              .append(String.format(Locale.FRANCE, "%.2f", t.getNoteSur20())).append(';')
              .append(t.isHorsDelai() ? "oui" : "non").append(';').append(t.isCorrectionEnAttente() ? "oui" : "non");
            Map<Competence, double[]> parComp = parCompetence(t);
            competences.forEach(c -> {
                double[] v = parComp.get(c);
                sb.append(';').append(v == null || v[1] == 0 ? "" : String.format(Locale.FRANCE, "%.0f", 100 * v[0] / v[1]));
            });
            sb.append("\n");
        }
        String nom = "resultats-evaluation-" + id + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nom + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/tentatives/{id}")
    @Transactional(readOnly = true)
    public String tentative(@PathVariable Long id, Model model) {
        Tentative t = tentatives.findById(id).orElseThrow(NonTrouveException::new);
        model.addAttribute("tentative", t);
        model.addAttribute("evaluation", t.getEvaluation());
        model.addAttribute("parCompetence", parCompetence(t));
        model.addAttribute("admin", true);
        return "apprenant/resultat";
    }

    @PostMapping("/reponses/{id}/noter")
    @Transactional
    public String noter(@PathVariable Long id, @RequestParam double points,
                        @RequestParam(required = false) String commentaire, RedirectAttributes ra) {
        Reponse r = reponses.findById(id).orElseThrow(NonTrouveException::new);
        service.noter(r, points, commentaire);
        ra.addFlashAttribute("succes", "Note enregistrée.");
        return "redirect:/admin/tentatives/" + r.getTentative().getId() + "#reponse-" + id;
    }

    /** Supprime une tentative (pour permettre à l'apprenant de repasser l'évaluation). */
    @PostMapping("/tentatives/{id}/supprimer")
    @Transactional
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        Tentative t = tentatives.findById(id).orElseThrow(NonTrouveException::new);
        Long evalId = t.getEvaluation().getId();
        tentatives.delete(t);
        ra.addFlashAttribute("succes", "Tentative supprimée.");
        return "redirect:/admin/evaluations/" + evalId + "/resultats";
    }

    /** Score par compétence : [points, points max]. */
    public static Map<Competence, double[]> parCompetence(Tentative t) {
        Map<Competence, double[]> m = new LinkedHashMap<>();
        for (Reponse r : t.getReponses()) {
            Competence c = r.getItem().getExercice().getCompetence();
            if (c == null) continue;
            double[] v = m.computeIfAbsent(c, k -> new double[2]);
            v[0] += r.getPoints();
            v[1] += r.getPointsMax();
        }
        return m;
    }

    private static String csv(String s) {
        if (s == null) return "";
        return s.contains(";") || s.contains("\"") || s.contains("\n") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
