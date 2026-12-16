package Smart.Market.securite;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurService(
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Utilisateur creerUtilisateur(String identifiant, String motDePasse) {
        String identifiantNormalise = normaliserIdentifiant(identifiant);
        verifierMotDePasse(motDePasse);

        if (utilisateurRepository.existsByIdentifiant(identifiantNormalise)) {
            throw new IllegalArgumentException("Cet identifiant existe déjà.");
        }

        String hash = passwordEncoder.encode(motDePasse);
        Utilisateur utilisateur = new Utilisateur(identifiantNormalise, hash);
        return utilisateurRepository.save(utilisateur);
    }

    @Transactional
    public void changerMotDePasse(
            UUID utilisateurId,
            String ancienMotDePasse,
            String nouveauMotDePasse) {
        Objects.requireNonNull(utilisateurId, "L'identifiant de l'utilisateur est obligatoire.");
        Objects.requireNonNull(ancienMotDePasse, "L'ancien mot de passe est obligatoire.");
        verifierMotDePasse(nouveauMotDePasse);

        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable."));

        if (!utilisateur.isActif()
                || !passwordEncoder.matches(ancienMotDePasse, utilisateur.getMotDePasseHash())) {
            throw new IllegalArgumentException("Impossible de changer le mot de passe.");
        }

        utilisateur.modifierMotDePasseHash(passwordEncoder.encode(nouveauMotDePasse));
        utilisateurRepository.save(utilisateur);
    }

    private String normaliserIdentifiant(String identifiant) {
        Objects.requireNonNull(identifiant, "L'identifiant est obligatoire.");
        String resultat = identifiant.trim().toLowerCase(Locale.ROOT);

        if (resultat.isEmpty() || resultat.length() > 100) {
            throw new IllegalArgumentException("L'identifiant doit contenir entre 1 et 100 caractères.");
        }
        return resultat;
    }

    private void verifierMotDePasse(String motDePasse) {
        Objects.requireNonNull(motDePasse, "Le mot de passe est obligatoire.");

        if (motDePasse.isBlank()
                || motDePasse.length() < 12
                || motDePasse.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins 12 caractères et au maximum 72 octets UTF-8.");
        }
    }
}