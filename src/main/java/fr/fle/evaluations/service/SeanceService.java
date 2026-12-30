package fr.fle.evaluations.service;

import fr.fle.evaluations.model.Niveau;
import fr.fle.evaluations.model.Role;
import fr.fle.evaluations.model.Tentative;
import fr.fle.evaluations.model.Utilisateur;
import fr.fle.evaluations.repository.TentativeRepository;
import fr.fle.evaluations.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Séance : quelques comptes à pseudo créés ensemble avant une évaluation, puis supprimés ensemble
 * (avec leurs copies) par le formateur. Rien n'est supprimé automatiquement.
 */
@Service
@RequiredArgsConstructor
public class SeanceService {

    public static final int COMPTES_MAX = 5;

    /** Mots neutres et simples à lire, qui ne sont pas des prénoms courants. */
    private static final List<String> MOTS = List.of(
            "Tulipe", "Citron", "Orange", "Banane", "Cerise", "Tomate", "Carotte", "Melon", "Pomme", "Poire",
            "Soleil", "Lune", "Nuage", "Montagne", "Jardin", "Forêt", "Plage", "Rivière", "Lac", "Neige",
            "Lampe", "Table", "Livre", "Stylo", "Bateau", "Train", "Avion", "Moto", "Maison", "Musique",
            "Tigre", "Lapin", "Cheval", "Oiseau", "Poisson", "Tortue", "Girafe", "Mouton", "Canard", "Dauphin");

    private final UtilisateurRepository utilisateurs;
    private final TentativeRepository tentatives;
    private final PasswordEncoder encoder;
    private final GenerateurMotDePasse motsDePasse;
    private final SecureRandom random = new SecureRandom();

    public record Seance(String code, LocalDateTime creeLe, List<Utilisateur> comptes) {}

    /** Séance créée ou modifiée, avec les mots de passe en clair (identifiant → mot de passe), jamais enregistrés. */
    public record Acces(String code, Map<String, String> motsDePasse) {}

    public record Suppression(int comptes, int copies) {}

    /** Séances qui ont encore des comptes, de la plus récente à la plus ancienne. */
    @Transactional(readOnly = true)
    public List<Seance> ouvertes() {
        Map<String, List<Utilisateur>> parCode = new LinkedHashMap<>();
        for (Utilisateur u : utilisateurs.findByRoleAndSeanceIsNotNullOrderByIdDesc(Role.APPRENANT)) {
            parCode.computeIfAbsent(u.getSeance(), k -> new ArrayList<>()).addFirst(u);
        }
        return parCode.entrySet().stream().map(e -> seance(e.getKey(), e.getValue())).toList();
    }

    @Transactional(readOnly = true)
    public Optional<Seance> trouver(String code) {
        List<Utilisateur> comptes = comptes(code);
        return comptes.isEmpty() ? Optional.empty() : Optional.of(seance(code, comptes));
    }

    @Transactional
    public Acces creer(int nombre, Niveau niveau, String groupe) {
        if (nombre < 1 || nombre > COMPTES_MAX) {
            throw new IllegalArgumentException("Une séance contient de 1 à " + COMPTES_MAX + " comptes.");
        }
        String code = UUID.randomUUID().toString();
        List<String> mots = new ArrayList<>(MOTS);
        Collections.shuffle(mots, random);
        Map<String, String> acces = new LinkedHashMap<>();
        for (String mot : mots.subList(0, nombre)) {
            Utilisateur u = new Utilisateur();
            // Le numéro évite de redonner l'identifiant d'une séance précédente.
            String base = Texte.sansAccents(mot.toLowerCase(Locale.FRENCH));
            int numero;
            do numero = 10 + random.nextInt(90); while (utilisateurs.existsByIdentifiant(base + numero));
            u.setIdentifiant(base + numero);
            u.setNom(mot + " " + numero);
            u.setPrenom("");
            u.setSeance(code);
            u.setNiveau(niveau);
            u.setGroupe(groupe == null || groupe.isBlank() ? null : groupe.trim());
            String mdp = motsDePasse.generer();
            u.setMotDePasse(encoder.encode(mdp));
            utilisateurs.save(u);
            acces.put(u.getIdentifiant(), mdp);
        }
        return new Acces(code, acces);
    }

    /** Remplace les mots de passe de toute la séance ; vide si la séance n'existe plus. */
    @Transactional
    public Acces nouveauxMotsDePasse(String code) {
        Map<String, String> acces = new LinkedHashMap<>();
        for (Utilisateur u : comptes(code)) {
            String mdp = motsDePasse.generer();
            u.setMotDePasse(encoder.encode(mdp));
            utilisateurs.save(u);
            acces.put(u.getIdentifiant(), mdp);
        }
        return new Acces(code, acces);
    }

    /** Supprime définitivement les comptes de la séance et leurs copies, et rien d'autre. */
    @Transactional
    public Suppression supprimer(String code) {
        List<Utilisateur> comptes = comptes(code);
        int copies = 0;
        for (Utilisateur u : comptes) {
            List<Tentative> ts = tentatives.findByApprenantOrderByDebutDesc(u);
            copies += ts.size();
            tentatives.deleteAll(ts);
        }
        utilisateurs.deleteAll(comptes);
        return new Suppression(comptes.size(), copies);
    }

    private List<Utilisateur> comptes(String code) {
        return utilisateurs.findByRoleAndSeanceOrderByIdAsc(Role.APPRENANT, code);
    }

    private static Seance seance(String code, List<Utilisateur> comptes) {
        return new Seance(code, comptes.getFirst().getCreeLe(), comptes);
    }
}
