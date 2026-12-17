package Smart.Market.gestion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "depense")
public class Depense {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Version
    long version;

    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    UUID cleOperation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    CategorieDepense categorie;

    @Column(nullable = false, length = 500, updatable = false)
    String description;

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal montant;

    @Column(name = "date_depense", nullable = false, updatable = false)
    LocalDate dateDepense;

    @Column(name = "cree_par", nullable = false, length = 150, updatable = false)
    String creePar;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    @Column(name = "annulee_par", length = 150)
    String annuleePar;

    @Column(name = "annulee_le")
    Instant annuleeLe;

    @Column(name = "motif_annulation", length = 500)
    String motifAnnulation;

    protected Depense() {
    }

    Depense(
            UUID cleOperation,
            CategorieDepense categorie,
            String description,
            BigDecimal montant,
            LocalDate dateDepense,
            String auteur) {
        this.cleOperation = cleOperation;
        this.categorie = categorie;
        this.description = description;
        this.montant = montant;
        this.dateDepense = dateDepense;
        this.creePar = auteur;
        this.creeLe = Instant.now();
    }
}