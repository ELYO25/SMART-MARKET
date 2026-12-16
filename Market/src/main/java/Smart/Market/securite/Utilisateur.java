package Smart.Market.securite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "utilisateur")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String identifiant;

    @Column(name = "mot_de_passe_hash", nullable = false, length = 255)
    private String motDePasseHash;

    @Column(nullable = false)
    private boolean actif = true;
    
    @Column(name = "echecs_connexion", nullable = false)
    private int echecsConnexion;

    @Column(name = "verrouille_jusqua")
    private Instant verrouilleJusqua;

    @ManyToMany
    @JoinTable(
            name = "utilisateur_role",
            joinColumns = @JoinColumn(name = "utilisateur_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    protected Utilisateur() {
    }

    public Utilisateur(String identifiant, String motDePasseHash) {
        this.identifiant = Objects.requireNonNull(
                identifiant, "L'identifiant est obligatoire."
        ).trim().toLowerCase(Locale.ROOT);

        if (this.identifiant.isEmpty()) {
            throw new IllegalArgumentException("L'identifiant est obligatoire.");
        }

        modifierMotDePasseHash(motDePasseHash);
    }

    public void modifierMotDePasseHash(String motDePasseHash) {
        Objects.requireNonNull(motDePasseHash, "Le mot de passe chiffré est obligatoire.");

        if (!motDePasseHash.matches("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}")) {
            throw new IllegalArgumentException("Un hash BCrypt valide est obligatoire.");
        }

        this.motDePasseHash = motDePasseHash;
    }
    public boolean estVerrouille(Instant maintenant) {
        return verrouilleJusqua != null && verrouilleJusqua.isAfter(maintenant);
    }

    public void enregistrerEchecConnexion(Instant maintenant) {
        if (verrouilleJusqua != null && !verrouilleJusqua.isAfter(maintenant)) {
            echecsConnexion = 0;
            verrouilleJusqua = null;
        }

        echecsConnexion++;

        if (echecsConnexion >= 5) {
            verrouilleJusqua = maintenant.plus(Duration.ofMinutes(15));
        }
    }

    public void reinitialiserEchecsConnexion() {
        echecsConnexion = 0;
        verrouilleJusqua = null;
    }

    public void ajouterRole(Role role) {
        roles.add(Objects.requireNonNull(role));
    }

    public void retirerRole(Role role) {
        roles.remove(role);
    }

    public void desactiver() {
        actif = false;
    }

    public void activer() {
        actif = true;
    }

    public UUID getId() {
        return id;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    String getMotDePasseHash() {
        return motDePasseHash;
    }

    public boolean isActif() {
        return actif;
    }

    public Set<Role> getRoles() {
        return Collections.unmodifiableSet(roles);
    }
}