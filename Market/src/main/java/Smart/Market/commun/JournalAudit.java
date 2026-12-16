package Smart.Market.commun;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
@Entity
@Table(name = "journal_audit")
public class JournalAudit {
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;
    @Column(name = "cree_le", nullable = false, updatable = false)
    private Instant creeLe;
    @Column(name = "acteur", nullable = false, length = 150, updatable = false)
    private String acteur;
    @Column(name = "action", nullable = false, length = 100, updatable = false)
    private String action;
    @Column(name = "type_entite", nullable = false, length = 150, updatable = false)
    private String typeEntite;
    @Column(name = "identifiant_entite", length = 150, updatable = false)
    private String identifiantEntite;
    @Column(name = "details", length = 2000, updatable = false)
    private String details;
    protected JournalAudit() {
    }
    public JournalAudit(
            String acteur,
            String action,
            String typeEntite,
            String identifiantEntite,
            String details) {
        this.id = UUID.randomUUID();
        this.creeLe = Instant.now();
        this.acteur = verifierTexte(acteur, "L’acteur est obligatoire.");
        this.action = verifierTexte(action, "L’action est obligatoire.");
        this.typeEntite = verifierTexte(typeEntite, "Le type d’entité est obligatoire.");
        this.identifiantEntite = identifiantEntite;
        this.details = details;
    }
    private static String verifierTexte(String texte, String message) {
        Objects.requireNonNull(texte, message);
        if (texte.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return texte.trim();
    }
    public UUID getId() {
        return id;
    }
    public Instant getCreeLe() {
        return creeLe;
    }
    public String getActeur() {
        return acteur;
    }
    public String getAction() {
        return action;
    }
    public String getTypeEntite() {
        return typeEntite;
    }
    public String getIdentifiantEntite() {
        return identifiantEntite;
    }
    public String getDetails() {
        return details;
    }
}