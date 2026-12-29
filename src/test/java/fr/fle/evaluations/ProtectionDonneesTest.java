package fr.fle.evaluations;

import fr.fle.evaluations.model.*;
import fr.fle.evaluations.repository.*;
import fr.fle.evaluations.service.BlocageConnexion;
import fr.fle.evaluations.service.MotsDePasse;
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

/** Parcours HTTP réels : comptes sous code, mot de passe provisoire, blocage, suppression, page d'information. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:protection;MODE=MySQL;DB_CLOSE_DELAY=-1")
class ProtectionDonneesTest {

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
    void compteSousCode_puisMotDePasseObligatoire() throws Exception {
        String page = admin().post("/admin/apprenants", "/admin/apprenants/creer", Map.of("nombre", "2", "groupe", "Test")).body();
        Matcher m = Pattern.compile("(fle-[a-z0-9]{4})</td><td class=\"font-monospace\">([A-Za-z0-9]{10})<").matcher(page);
        assertThat(m.find()).isTrue();
        String code = m.group(1), mdp = m.group(2);
        assertThat(m.find()).isTrue();
        assertThat(utilisateurs.findByIdentifiant(code).orElseThrow().getNomComplet()).isEqualTo(code);

        Navigateur n = new Navigateur();
        assertThat(n.connexion(code, mdp).uri().getPath()).isEqualTo("/mot-de-passe");
        assertThat(n.get("/apprenant").uri().getPath()).isEqualTo("/mot-de-passe");
        // Trop simple : refusé
        assertThat(n.post("/mot-de-passe", "/mot-de-passe", Map.of("actuel", mdp, "nouveau", "soleil12", "confirmation", "soleil12"))
                .body()).contains("trop simple");
        assertThat(n.post("/mot-de-passe", "/mot-de-passe", Map.of("actuel", mdp, "nouveau", "Soleil2Pluie", "confirmation", "Soleil2Pluie"))
                .uri().getPath()).isEqualTo("/apprenant");
        assertThat(n.get("/apprenant").body()).contains("Bonjour !");
        assertThat(new Navigateur().connexion(code, "Soleil2Pluie").uri().getPath()).isEqualTo("/apprenant");
    }

    @Test
    void ancienCompte_nonModifieTantQueLeFormateurNAgitPas() throws Exception {
        Utilisateur u = ancienCompte("fatou.diallo");
        Navigateur n = new Navigateur();
        assertThat(n.connexion("fatou.diallo", "ancien1").uri().getPath()).isEqualTo("/apprenant");
        assertThat(n.get("/apprenant").body()).contains("Bonjour Fatou !");

        String fiche = "/admin/apprenants/" + u.getId();
        assertThat(admin().post(fiche, fiche + "/remplacer-nom", Map.of()).body()).contains("Nom effacé").doesNotContain("Diallo");
        Utilisateur apres = utilisateurs.findById(u.getId()).orElseThrow();
        assertThat(apres.isSousCode()).isTrue();
        assertThat(apres.getIdentifiant()).startsWith("fle-");
        // L'ancienne session est fermée, la connexion se fait avec le code
        assertThat(n.get("/apprenant").uri().getPath()).isEqualTo("/login");
        assertThat(new Navigateur().connexion(apres.getIdentifiant(), "ancien1").uri().getPath()).isEqualTo("/apprenant");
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
    }

    @Test
    void blocageApresDixErreurs() throws Exception {
        ancienCompte("a.bloquer");
        Navigateur n = new Navigateur();
        for (int i = 0; i < BlocageConnexion.ESSAIS_MAX; i++) n.connexion("a.bloquer", "faux");
        assertThat(n.connexion("a.bloquer", "ancien1").uri().getPath()).isEqualTo("/login");
        // Un nouveau mot de passe donné par le formateur débloque le compte
        Utilisateur u = utilisateurs.findByIdentifiant("a.bloquer").orElseThrow();
        String fiche = "/admin/apprenants/" + u.getId();
        Matcher m = Pattern.compile("a\\.bloquer : ([A-Za-z0-9]{10})").matcher(admin().post(fiche, fiche + "/mot-de-passe", Map.of()).body());
        assertThat(m.find()).isTrue();
        assertThat(n.connexion("a.bloquer", m.group(1)).uri().getPath()).isEqualTo("/mot-de-passe");
    }

    @Test
    void pageInformationPublique() throws Exception {
        HttpResponse<String> r = new Navigateur().get("/confidentialite");
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.uri().getPath()).isEqualTo("/confidentialite");
        assertThat(r.body()).contains("à compléter", "CNIL");
    }

    @Test
    void reglesMotDePasse() {
        for (int i = 0; i < 200; i++) assertThat(MotsDePasse.assezSolide(MotsDePasse.provisoire())).isTrue();
        assertThat(MotsDePasse.assezSolide("Abc123")).isFalse();
        assertThat(MotsDePasse.assezSolide("abcdefgh1")).isFalse();
        assertThat(MotsDePasse.assezSolide("A1" + "é".repeat(40))).isFalse();
    }
}
