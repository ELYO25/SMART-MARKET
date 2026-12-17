package Smart.Market.synchronisation;

import Smart.Market.gestion.CategorieDepense;
import Smart.Market.gestion.GestionService;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "operation_synchronisee")
public class OperationSynchronisee {
    @Id
    @Column(name = "cle_operation", nullable = false, updatable = false)
    UUID cleOperation;

    @Version
    long version;

    @Column(name = "appareil_id", nullable = false, updatable = false)
    UUID appareilId;

    @Column(name = "date_client", nullable = false, updatable = false)
    Instant dateClient;

    @Column(nullable = false, length = 150, updatable = false)
    String auteur;

    @Column(name = "depense_id", nullable = false, updatable = false)
    UUID depenseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    CategorieDepense categorie;

    @Column(nullable = false, length = 500, updatable = false)
    String description;

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal montant;

    @Column(name = "date_depense", nullable = false, updatable = false)
    LocalDate dateDepense;

    @Column(name = "applique_le", nullable = false, updatable = false)
    Instant appliqueLe;

    protected OperationSynchronisee() {
    }

    OperationSynchronisee(UUID appareilId, Instant dateClient,
                          GestionService.DepenseDto depense) {
        this.cleOperation = depense.cleOperation();
        this.appareilId = appareilId;
        this.dateClient = dateClient;
        this.auteur = depense.creePar();
        this.depenseId = depense.id();
        this.categorie = depense.categorie();
        this.description = depense.description();
        this.montant = depense.montant();
        this.dateDepense = depense.dateDepense();
        this.appliqueLe = Instant.now();
    }
}