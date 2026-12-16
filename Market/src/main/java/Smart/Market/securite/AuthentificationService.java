package Smart.Market.securite;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthentificationService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final String hashFictif;

    public AuthentificationService(
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.hashFictif = passwordEncoder.encode("verification-fictive");
    }

    @Transactional
    public boolean verifierIdentifiants(String identifiant, String motDePasse) {
        if (identifiant == null || motDePasse == null) {
            return false;
        }

        String identifiantNormalise = identifiant.trim().toLowerCase(Locale.ROOT);
        if (identifiantNormalise.isEmpty() || identifiantNormalise.length() > 100) {
            return false;
        }

        Optional<Utilisateur> resultat =
                utilisateurRepository.trouverPourConnexion(identifiantNormalise);

        if (resultat.isEmpty()) {
            passwordEncoder.matches(motDePasse, hashFictif);
            return false;
        }

        Utilisateur utilisateur = resultat.get();
        Instant maintenant = Instant.now();

        boolean motDePasseCorrect =
                passwordEncoder.matches(motDePasse, utilisateur.getMotDePasseHash());

        if (!utilisateur.isActif() || utilisateur.estVerrouille(maintenant)) {
            return false;
        }

        if (!motDePasseCorrect) {
            utilisateur.enregistrerEchecConnexion(maintenant);
            return false;
        }

        utilisateur.reinitialiserEchecsConnexion();
        return true;
    }
}