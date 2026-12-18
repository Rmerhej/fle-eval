package fr.fle.evaluations.web;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.EvaluationRepository;
import fr.fle.evaluations.repository.ExerciceRepository;
import fr.fle.evaluations.repository.ItemRepository;
import fr.fle.evaluations.repository.TentativeRepository;
import fr.fle.evaluations.service.StockageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminExerciceController {

    private final EvaluationRepository evaluations;
    private final ExerciceRepository exercices;
    private final ItemRepository items;
    private final TentativeRepository tentatives;
    private final StockageService stockage;

    @GetMapping("/evaluations/{evalId}/exercices/nouveau")
    public String nouveau(@PathVariable Long evalId, @RequestParam(defaultValue = "TEXTE_A_TROUS") TypeExercice type, Model model) {
        Evaluation e = evaluations.findById(evalId).orElseThrow(NonTrouveException::new);
        Exercice ex = new Exercice();
        ex.setEvaluation(e);
        ex.setType(type);
        ex.setOrdre(e.getExercices().size() + 1);
        return formulaire(ex, model);
    }

    @GetMapping("/exercices/{id}")
    public String modifier(@PathVariable Long id, Model model) {
        return formulaire(trouver(id), model);
    }

    private String formulaire(Exercice ex, Model model) {
        model.addAttribute("exercice", ex);
        model.addAttribute("evaluation", ex.getEvaluation());
        model.addAttribute("types", TypeExercice.values());
        model.addAttribute("competences", Competence.values());
        model.addAttribute("verrouille", ex.getEvaluation().getId() != null && tentatives.countByEvaluation(ex.getEvaluation()) > 0);
        return "admin/exercice";
    }

    @PostMapping("/exercices/enregistrer")
    @Transactional
    public String enregistrer(@RequestParam(required = false) Long id,
                              @RequestParam(required = false) Long evaluationId,
                              @RequestParam TypeExercice type,
                              @RequestParam(required = false) Competence competence,
                              @RequestParam(required = false) String notion,
                              @RequestParam String consigne,
                              @RequestParam(required = false) String support,
                              @RequestParam(defaultValue = "0") int ordre,
                              @RequestParam(required = false) Integer ecoutesMax,
                              @RequestParam(required = false) MultipartFile fichierAudio,
                              @RequestParam(defaultValue = "false") boolean retirerAudio,
                              RedirectAttributes ra) throws IOException {
        Exercice ex;
        if (id == null) {
            Evaluation e = evaluations.findById(evaluationId).orElseThrow(NonTrouveException::new);
            ex = new Exercice();
            ex.setEvaluation(e);
            e.getExercices().add(ex);
        } else {
            ex = trouver(id);
        }
        ex.setType(type);
        ex.setCompetence(competence);
        ex.setNotion(notion == null || notion.isBlank() ? null : notion.trim());
        ex.setConsigne(consigne.trim());
        ex.setSupport(support == null || support.isBlank() ? null : support);
        ex.setOrdre(ordre);
        ex.setEcoutesMax(ecoutesMax != null && ecoutesMax > 0 ? ecoutesMax : null);
        try {
            String audio = stockage.enregistrerAudio(fichierAudio);
            if (audio != null) ex.setAudio(audio);
            else if (retirerAudio) ex.setAudio(null);
        } catch (IllegalArgumentException err) {
            ra.addFlashAttribute("erreur", err.getMessage());
        }
        exercices.save(ex);
        ra.addFlashAttribute("succes", "Exercice enregistré.");
        return "redirect:/admin/exercices/" + ex.getId();
    }

    @PostMapping("/exercices/{id}/supprimer")
    @Transactional
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        Exercice ex = trouver(id);
        Long evalId = ex.getEvaluation().getId();
        if (tentatives.countByEvaluation(ex.getEvaluation()) > 0) {
            ra.addFlashAttribute("erreur", "Impossible de supprimer un exercice d'une évaluation déjà passée.");
            return "redirect:/admin/exercices/" + id;
        }
        ex.getEvaluation().getExercices().remove(ex);
        exercices.delete(ex);
        ra.addFlashAttribute("succes", "Exercice supprimé.");
        return "redirect:/admin/evaluations/" + evalId;
    }

    @PostMapping("/exercices/{id}/items")
    @Transactional
    public String enregistrerItem(@PathVariable Long id,
                                  @RequestParam(required = false) Long itemId,
                                  @RequestParam(required = false) String enonce,
                                  @RequestParam(required = false) String options,
                                  @RequestParam(required = false) String reponseAttendue,
                                  @RequestParam(required = false) String explication,
                                  @RequestParam(defaultValue = "1") double points,
                                  @RequestParam(defaultValue = "0") int ordre,
                                  @RequestParam(required = false) MultipartFile fichierAudio,
                                  @RequestParam(defaultValue = "false") boolean retirerAudio,
                                  @RequestParam(required = false) MultipartFile fichierImage,
                                  @RequestParam(defaultValue = "false") boolean retirerImage,
                                  RedirectAttributes ra) throws IOException {
        Exercice ex = trouver(id);
        Item item;
        if (itemId == null) {
            item = new Item();
            item.setExercice(ex);
            ex.getItems().add(item);
        } else {
            item = items.findById(itemId).filter(i -> i.getExercice().getId().equals(id)).orElseThrow(NonTrouveException::new);
        }
        item.setEnonce(vide(enonce));
        item.setOptions(vide(options));
        item.setReponseAttendue(vide(reponseAttendue));
        item.setExplication(vide(explication));
        item.setPoints(points > 0 ? points : 1);
        item.setOrdre(ordre > 0 ? ordre : ex.getItems().size());
        try {
            String audio = stockage.enregistrerAudio(fichierAudio);
            if (audio != null) item.setAudio(audio);
            else if (retirerAudio) item.setAudio(null);
            String image = stockage.enregistrerImage(fichierImage);
            if (image != null) item.setImage(image);
            else if (retirerImage) item.setImage(null);
        } catch (IllegalArgumentException err) {
            ra.addFlashAttribute("erreur", err.getMessage());
        }
        String probleme = verifier(ex.getType(), item);
        if (probleme != null && !ra.getFlashAttributes().containsKey("erreur")) ra.addFlashAttribute("erreur", probleme);
        else ra.addFlashAttribute("succes", "Question enregistrée.");
        items.save(item);
        return "redirect:/admin/exercices/" + id + "#item-" + item.getId();
    }

    @PostMapping("/items/{itemId}/supprimer")
    @Transactional
    public String supprimerItem(@PathVariable Long itemId, RedirectAttributes ra) {
        Item item = items.findById(itemId).orElseThrow(NonTrouveException::new);
        Exercice ex = item.getExercice();
        if (tentatives.countByEvaluation(ex.getEvaluation()) > 0) {
            ra.addFlashAttribute("erreur", "Impossible de supprimer une question d'une évaluation déjà passée.");
        } else {
            ex.getItems().remove(item);
            items.delete(item);
            ra.addFlashAttribute("succes", "Question supprimée.");
        }
        return "redirect:/admin/exercices/" + ex.getId();
    }

    /** Contrôle de cohérence de la saisie, pour prévenir l'administrateur. */
    private String verifier(TypeExercice type, Item i) {
        return switch (type) {
            case TEXTE_A_TROUS -> i.getEnonce() == null || !i.getEnonce().contains("[")
                    ? "Attention : aucun trou [entre crochets] dans l'énoncé." : null;
            case QCM -> i.lignesOptions().stream().noneMatch(l -> l.startsWith("*"))
                    ? "Attention : marquez au moins une bonne option avec *." : null;
            case VRAI_FAUX -> i.getReponseAttendue() == null
                    || !i.getReponseAttendue().trim().toLowerCase().matches("vrai|faux")
                    ? "Attention : la réponse attendue doit être « vrai » ou « faux »." : null;
            case DICTEE -> i.getReponseAttendue() == null ? "Attention : saisissez la transcription attendue." : null;
            case PRODUCTION_LIBRE -> null;
            case IMAGE_NOM -> i.getImage() == null ? "Attention : ajoutez une image."
                    : i.getReponseAttendue() == null ? "Attention : saisissez le nom attendu." : null;
            default -> i.getReponseAttendue() == null ? "Attention : saisissez la réponse attendue." : null;
        };
    }

    private static String vide(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private Exercice trouver(Long id) {
        return exercices.findById(id).orElseThrow(NonTrouveException::new);
    }
}
