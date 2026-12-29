package fr.fle.evaluations;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.*;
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

/** Suppression d'un apprenant et de ses copies, par de vraies requêtes HTTP. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:suppression;MODE=MySQL;DB_CLOSE_DELAY=-1")
class SuppressionApprenantTest {

    @Value("${local.server.port}") int port;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired TentativeRepository tentatives;
    @Autowired ReponseRepository reponses;
    @Autowired EvaluationRepository evaluations;
    @Autowired TentativeService service;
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

    @Test
    void supprimerUnApprenantEffaceSesCopies() throws Exception {
        Utilisateur u = ancienCompte("a.supprimer");
        Utilisateur autre = ancienCompte("a.garder");
        for (Utilisateur x : List.of(u, autre)) {
            transaction.executeWithoutResult(s -> service.soumettre(service.demarrer(
                    evaluations.findByPublieeTrueOrderByCreeLeDesc().getFirst(), x), Map.of()));
        }
        long avant = reponses.count();
        String fiche = "/admin/apprenants/" + u.getId();
        assertThat(admin().post(fiche, fiche + "/supprimer", Map.of()).body()).contains("1 copie(s)");
        assertThat(utilisateurs.findById(u.getId())).isEmpty();
        assertThat(tentatives.findByApprenantOrderByDebutDesc(autre)).hasSize(1);
        assertThat(reponses.count()).isEqualTo(avant / 2).isPositive();
        assertThat(evaluations.count()).isPositive();
    }

    @Test
    void compteAdministrateurProtege() throws Exception {
        Utilisateur a = utilisateurs.findByIdentifiant("admin").orElseThrow();
        assertThat(admin().post("/admin/apprenants", "/admin/apprenants/" + a.getId() + "/supprimer", Map.of()).statusCode()).isEqualTo(404);
        assertThat(utilisateurs.findById(a.getId())).isPresent();
    }
}
