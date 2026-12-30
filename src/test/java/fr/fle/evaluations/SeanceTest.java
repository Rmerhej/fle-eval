package fr.fle.evaluations;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.*;
import fr.fle.evaluations.service.SeanceService;
import fr.fle.evaluations.service.TentativeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.*;

import static org.assertj.core.api.Assertions.assertThat;

/** Séance avec pseudos (création groupée, suppression groupée), par de vraies requêtes HTTP. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:seance;MODE=MySQL;DB_CLOSE_DELAY=-1")
class SeanceTest {

    @Value("${local.server.port}") int port;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired TentativeRepository tentatives;
    @Autowired ReponseRepository reponses;
    @Autowired EvaluationRepository evaluations;
    @Autowired TentativeService service;
    @Autowired SeanceService seances;
    @Autowired PasswordEncoder encoder;
    @Autowired TransactionTemplate transaction;

    /** Navigateur minimal : cookies, redirections et jeton CSRF. */
    class Navigateur {
        final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL).proxy(HttpClient.Builder.NO_PROXY).build();

        HttpResponse<String> get(String chemin) throws Exception {
            return client.send(HttpRequest.newBuilder(uri(chemin)).build(), HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> post(String page, String chemin, Map<String, String> champs) throws Exception {
            Matcher m = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(get(page).body());
            assertThat(m.find()).as("jeton CSRF sur " + page).isTrue();
            StringBuilder corps = new StringBuilder("_csrf=" + enc(m.group(1)));
            champs.forEach((k, v) -> corps.append('&').append(k).append('=').append(enc(v)));
            return client.send(HttpRequest.newBuilder(uri(chemin)).header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(corps.toString())).build(), HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> connexion(String identifiant, String mdp) throws Exception {
            return post("/login", "/login", Map.of("username", identifiant, "password", mdp));
        }
    }

    private URI uri(String chemin) { return URI.create("http://localhost:" + port + chemin); }
    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private Navigateur admin() throws Exception {
        Navigateur n = new Navigateur();
        assertThat(n.connexion("admin", "admin").uri().getPath()).isEqualTo("/admin");
        return n;
    }

    private Utilisateur ancienCompte(String identifiant) {
        Utilisateur u = new Utilisateur();
        u.setIdentifiant(identifiant);
        u.setPrenom("Fatou");
        u.setNom("Diallo");
        u.setMotDePasse(encoder.encode("ancien1"));
        return utilisateurs.save(u);
    }

    private void passer(Utilisateur u) {
        transaction.executeWithoutResult(s -> service.soumettre(service.demarrer(
                evaluations.findByPublieeTrueOrderByCreeLeDesc().getFirst(), u), Map.of()));
    }

    private List<Utilisateur> comptes(String code) {
        return utilisateurs.findByRoleAndSeanceOrderByIdAsc(Role.APPRENANT, code);
    }

    @Test
    void creerPuisSupprimerUneSeance() throws Exception {
        Navigateur admin = admin();
        HttpResponse<String> page = admin.post("/admin/apprenants", "/admin/seances/creer", Map.of("nombre", "5", "niveau", "A1"));
        String chemin = page.uri().getPath();
        String code = chemin.substring(chemin.lastIndexOf('/') + 1);
        List<Utilisateur> comptes = comptes(code);
        assertThat(comptes).hasSize(5).allSatisfy(u -> {
            assertThat(u.getPrenom()).isEmpty();
            assertThat(u.getIdentifiant()).matches("[a-z]+[0-9]{2}");
            assertThat(u.getNiveau()).isEqualTo(Niveau.A1);
        });

        // Les mots de passe affichés (une seule fois) permettent de se connecter.
        Utilisateur premier = comptes.getFirst();
        Matcher m = Pattern.compile(premier.getIdentifiant() + "</td><td[^>]*>([a-z0-9]{8})</td>").matcher(page.body());
        assertThat(m.find()).isTrue();
        Navigateur apprenant = new Navigateur();
        assertThat(apprenant.connexion(premier.getIdentifiant(), m.group(1)).uri().getPath()).isEqualTo("/apprenant");
        assertThat(apprenant.get("/apprenant").body()).contains("Bonjour " + premier.getNomComplet() + " !");
        assertThat(admin.get(chemin).body()).doesNotContain(m.group(1));

        SeanceService.Acces autreSeance = seances.creer(1, null, null);
        Utilisateur habituel = ancienCompte("compte.habituel");
        passer(premier);
        passer(habituel);
        passer(comptes(autreSeance.code()).getFirst());
        long reponsesAvant = reponses.count();
        assertThat(admin.get(chemin).body()).contains("Voir la copie", "Points à retravailler");
        assertThat(admin.get("/admin/apprenants").body()).contains(chemin);

        assertThat(admin.post(chemin, chemin + "/supprimer", Map.of()).body()).contains("5 compte(s) et 1 copie(s)");
        assertThat(comptes(code)).isEmpty();
        assertThat(comptes(autreSeance.code())).hasSize(1);
        assertThat(tentatives.findByApprenantOrderByDebutDesc(habituel)).hasSize(1);
        assertThat(tentatives.count()).isEqualTo(2);
        assertThat(reponses.count()).isEqualTo(reponsesAvant * 2 / 3).isPositive();
        assertThat(admin.get(chemin).statusCode()).isEqualTo(404);

        // L'apprenant encore connecté revient à la page de connexion et peut s'en servir.
        HttpResponse<String> fin = apprenant.get("/apprenant");
        assertThat(fin.uri().toString()).endsWith("/login?termine");
        assertThat(fin.body()).contains("La séance est terminée");
        assertThat(apprenant.get("/").uri().getPath()).isEqualTo("/login");
    }

    @Test
    void nombreDeComptesLimite() throws Exception {
        Navigateur admin = admin();
        long avant = utilisateurs.count();
        for (String n : List.of("0", "6")) {
            assertThat(admin.post("/admin/apprenants", "/admin/seances/creer", Map.of("nombre", n)).body()).contains("de 1 à 5 comptes");
        }
        assertThat(utilisateurs.count()).isEqualTo(avant);
    }

    @Test
    void ficheEtMotsDePasseDUnCompteDeSeance() throws Exception {
        Navigateur admin = admin();
        String code = seances.creer(1, null, null).code();
        Utilisateur u = comptes(code).getFirst();
        String fiche = "/admin/apprenants/" + u.getId();
        assertThat(admin.get(fiche).body()).doesNotContain("name=\"nom\"");
        admin.post(fiche, fiche + "/modifier", Map.of("nom", "Diallo", "prenom", "Fatou", "niveau", "A2", "actif", "true"));
        Utilisateur apres = utilisateurs.findById(u.getId()).orElseThrow();
        assertThat(apres.getNomComplet()).isEqualTo(u.getNomComplet());
        assertThat(apres.getNiveau()).isEqualTo(Niveau.A2);

        String page = "/admin/seances/" + code;
        assertThat(admin.post(page, page + "/mots-de-passe", Map.of()).body()).contains("Notez ces mots de passe");
        assertThat(utilisateurs.findById(u.getId()).orElseThrow().getMotDePasse()).isNotEqualTo(u.getMotDePasse());
    }

    @Test
    void reserveeAuFormateur() throws Exception {
        SeanceService.Acces acces = seances.creer(1, null, null);
        var identifiants = acces.motsDePasse().entrySet().iterator().next();
        Navigateur n = new Navigateur();
        n.connexion(identifiants.getKey(), identifiants.getValue());
        assertThat(n.get("/admin/seances/" + acces.code()).statusCode()).isEqualTo(403);
    }
}
