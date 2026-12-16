package Smart.Market.securite;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class JetonService {

    private static final Duration DUREE = Duration.ofMinutes(30);
    private static final int MAX_SESSIONS = 1000;

    private final AuthentificationService authentificationService;
    private final UtilisateurRepository utilisateurRepository;
    private final SecureRandom aleatoire = new SecureRandom();

    private final Map<String, Session> sessions = new HashMap<>();

    private record Session(
            String identifiant,
            String motDePasseHash,
            Instant expiration) {
    }

    public record Connexion(String jeton, long expirationSecondes) {
    }

    public JetonService(
            AuthentificationService authentificationService,
            UtilisateurRepository utilisateurRepository) {
        this.authentificationService = authentificationService;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Transactional
    public Optional<Connexion> connecter(String identifiant, String motDePasse) {
        if (identifiant == null || motDePasse == null
                || motDePasse.getBytes(StandardCharsets.UTF_8).length > 72) {
            return Optional.empty();
        }

        if (!authentificationService.verifierIdentifiants(identifiant, motDePasse)) {
            return Optional.empty();
        }

        String nom = identifiant.trim().toLowerCase(java.util.Locale.ROOT);

        Utilisateur utilisateur = utilisateurRepository.findByIdentifiant(nom)
                .orElseThrow(() -> new IllegalStateException(
                        "Utilisateur introuvable après vérification."));

        Instant maintenant = Instant.now();

        synchronized (sessions) {
            sessions.values().removeIf(
                    session -> !session.expiration().isAfter(maintenant));

            if (sessions.size() >= MAX_SESSIONS) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Nombre maximal de sessions atteint.");
            }

            byte[] octets = new byte[32];
            String jeton;
            String empreinte;

            do {
                aleatoire.nextBytes(octets);
                jeton = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
                empreinte = empreinte(jeton);
            } while (sessions.containsKey(empreinte));

            sessions.put(
                    empreinte,
                    new Session(
                            utilisateur.getIdentifiant(),
                            utilisateur.getMotDePasseHash(),
                            maintenant.plus(DUREE)));

            return Optional.of(new Connexion(jeton, DUREE.toSeconds()));
        }
    }

    @Transactional(readOnly = true)
    public Optional<Authentication> authentifier(String jeton) {
        if (jeton == null || !jeton.matches("[A-Za-z0-9_-]{43}")) {
            return Optional.empty();
        }

        String empreinte = empreinte(jeton);
        Session session;

        synchronized (sessions) {
            session = sessions.get(empreinte);

            if (session == null) {
                return Optional.empty();
            }

            if (!session.expiration().isAfter(Instant.now())) {
                sessions.remove(empreinte);
                return Optional.empty();
            }
        }

        Optional<Utilisateur> resultat =
                utilisateurRepository.findByIdentifiant(session.identifiant());

        if (resultat.isEmpty()) {
            deconnecter(jeton);
            return Optional.empty();
        }

        Utilisateur utilisateur = resultat.get();

        if (!utilisateur.isActif()
                || utilisateur.estVerrouille(Instant.now())
                || !utilisateur.getMotDePasseHash().equals(session.motDePasseHash())) {
            deconnecter(jeton);
            return Optional.empty();
        }

        List<GrantedAuthority> autorisations = new ArrayList<>();

        for (Role role : utilisateur.getRoles()) {
            autorisations.add(new SimpleGrantedAuthority("ROLE_" + role.getNom()));

            for (Permission permission : role.getPermissions()) {
                autorisations.add(new SimpleGrantedAuthority(permission.getCode()));
            }
        }

        Authentication authentification =
                UsernamePasswordAuthenticationToken.authenticated(
                        utilisateur.getIdentifiant(),
                        null,
                        autorisations);

        return Optional.of(authentification);
    }

    public void deconnecter(String jeton) {
        if (jeton == null || !jeton.matches("[A-Za-z0-9_-]{43}")) {
            return;
        }

        synchronized (sessions) {
            sessions.remove(empreinte(jeton));
        }
    }

    private String empreinte(String jeton) {
        try {
            byte[] resultat = MessageDigest.getInstance("SHA-256")
                    .digest(jeton.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(resultat);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 est indisponible.", exception);
        }
    }
}