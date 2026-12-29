package fr.fle.evaluations.service;

import fr.fle.evaluations.model.Utilisateur;
import fr.fle.evaluations.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Bloque un compte pendant 15 minutes après 10 mots de passe faux de suite (en mémoire : remis à zéro au redémarrage). */
@Service
@RequiredArgsConstructor
public class BlocageConnexion {
    public static final int ESSAIS_MAX = 10;
    static final Duration DUREE = Duration.ofMinutes(15);

    private record Echecs(int nombre, Instant dernier) {
        boolean expire() { return dernier.plus(DUREE).isBefore(Instant.now()); }
    }

    private final UtilisateurRepository utilisateurs;
    /** Par id de compte : la base ignore la casse des identifiants, il ne faut pas compter « A » et « a » séparément. */
    private final Map<Long, Echecs> echecs = new ConcurrentHashMap<>();

    public boolean estBloque(Utilisateur u) {
        Echecs e = echecs.get(u.getId());
        return e != null && e.nombre() >= ESSAIS_MAX && !e.expire();
    }

    public void debloquer(Utilisateur u) { echecs.remove(u.getId()); }

    @EventListener
    public void echec(AuthenticationFailureBadCredentialsEvent event) {
        utilisateurs.findByIdentifiant(event.getAuthentication().getName().trim()).ifPresent(u ->
                echecs.merge(u.getId(), new Echecs(1, Instant.now()),
                        (avant, un) -> avant.expire() ? un : new Echecs(avant.nombre() + 1, un.dernier())));
    }

    @EventListener
    public void succes(AuthenticationSuccessEvent event) {
        utilisateurs.findByIdentifiant(event.getAuthentication().getName()).ifPresent(this::debloquer);
    }
}
