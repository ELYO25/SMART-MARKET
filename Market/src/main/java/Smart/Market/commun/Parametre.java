package Smart.Market.commun;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
@Entity
@Table(name = "parametre_application")
public class Parametre {
    @Id
    @Column(name = "cle", nullable = false, length = 100, updatable = false)
    private String cle;
    @Column(name = "valeur", nullable = false, length = 2000)
    private String valeur;
    @Column(name = "description", length = 500)
    private String description;
    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;
    protected Parametre() {
    }
    public Parametre(String cle, String valeur, String description) {
        this.cle = verifierTexte(cle, "La clé du paramètre est obligatoire.");
        this.valeur = Objects.requireNonNull(valeur, "La valeur du paramètre est obligatoire.");
        this.description = description;
    }
    public void mettreAJour(String valeur, String description) {
        this.valeur = Objects.requireNonNull(valeur, "La valeur du paramètre est obligatoire.");
        this.description = description;
    }
    @PrePersist
    @PreUpdate
    private void actualiserDateModification() {
        modifieLe = Instant.now();
    }
    private static String verifierTexte(String texte, String message) {
        Objects.requireNonNull(texte, message);
        if (texte.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return texte.trim();
    }
    public String getCle() {
        return cle;
    }
    public String getValeur() {
        return valeur;
    }
    public String getDescription() {
        return description;
    }
    public Instant getModifieLe() {
        return modifieLe;
    }
}