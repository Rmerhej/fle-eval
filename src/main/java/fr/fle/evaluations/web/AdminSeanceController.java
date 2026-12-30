package fr.fle.evaluations.web;

import fr.fle.evaluations.model.Niveau;
import fr.fle.evaluations.model.Tentative;
import fr.fle.evaluations.model.Utilisateur;
import fr.fle.evaluations.repository.TentativeRepository;
import fr.fle.evaluations.service.BilanService;
import fr.fle.evaluations.service.SeanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/seances")
@RequiredArgsConstructor
public class AdminSeanceController {

    private final SeanceService seances;
    private final TentativeRepository tentatives;
    private final BilanService bilans;

    public record Participant(Utilisateur compte, List<Tentative> copies, BilanService.Bilan bilan) {}

    @PostMapping("/creer")
    public String creer(@RequestParam int nombre, @RequestParam(required = false) Niveau niveau,
                        @RequestParam(required = false) String groupe, RedirectAttributes ra) {
        try {
            SeanceService.Acces acces = seances.creer(nombre, niveau, groupe);
            ra.addFlashAttribute("motsDePasse", acces.motsDePasse());
            return "redirect:/admin/seances/" + acces.code();
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/admin/apprenants";
        }
    }

    @GetMapping("/{code}")
    @Transactional(readOnly = true)
    public String seance(@PathVariable String code, Model model) {
        SeanceService.Seance s = seances.trouver(code).orElseThrow(NonTrouveException::new);
        List<Participant> participants = s.comptes().stream()
                .map(u -> new Participant(u, tentatives.findByApprenantOrderByDebutDesc(u), bilans.bilan(u))).toList();
        model.addAttribute("seance", s);
        model.addAttribute("participants", participants);
        return "admin/seance";
    }

    @PostMapping("/{code}/mots-de-passe")
    public String motsDePasse(@PathVariable String code, RedirectAttributes ra) {
        SeanceService.Acces acces = seances.nouveauxMotsDePasse(code);
        if (acces.motsDePasse().isEmpty()) throw new NonTrouveException();
        ra.addFlashAttribute("motsDePasse", acces.motsDePasse());
        return "redirect:/admin/seances/" + code;
    }

    @PostMapping("/{code}/supprimer")
    public String supprimer(@PathVariable String code, RedirectAttributes ra) {
        SeanceService.Suppression s = seances.supprimer(code);
        if (s.comptes() == 0) throw new NonTrouveException();
        ra.addFlashAttribute("succes", "Séance supprimée : " + s.comptes() + " compte(s) et " + s.copies() + " copie(s).");
        return "redirect:/admin/apprenants";
    }
}
