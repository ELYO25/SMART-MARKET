package Smart.Market.achat;

import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "facture_fournisseur",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_facture_fournisseur_numero",
                columnNames = {"fournisseur_id", "numero_normalise"}))
public class Facture {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    UUID cleOperation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commande_id", nullable = false, updatable = false)
    Commande commande;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false, updatable = false)
    Fournisseur fournisseur;

    @Column(nullable = false, length = 150, updatable = false)
    String numero;

    @Column(name = "numero_normalise", nullable = false, length = 150, updatable = false)
    String numeroNormalise;

    @Column(name = "date_facture", nullable = false, updatable = false)
    LocalDate dateFacture;

    @Column(name = "date_echeance")
    LocalDate dateEcheance;

    @Column(name = "date_echeance_initiale", updatable = false)
    LocalDate dateEcheanceInitiale;

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal montant;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    @Column(name = "cree_par", nullable = false, length = 150, updatable = false)
    String creePar;

    @ElementCollection
    @CollectionTable(name = "facture_reglement_externe",
            joinColumns = @JoinColumn(name = "facture_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_facture_reglement_cle", columnNames = "cle_operation"))
    @OrderColumn(name = "position")
    List<Reglement> reglements = new ArrayList<>();

    protected Facture() {
    }

    Facture(
            UUID cleOperation,
            Commande commande,
            String numero,
            String numeroNormalise,
            LocalDate dateFacture,
            BigDecimal montant,
            String auteur) {
        this.cleOperation = cleOperation;
        this.commande = commande;
        this.fournisseur = commande.getFournisseur();
        this.numero = numero;
        this.numeroNormalise = numeroNormalise;
        this.dateFacture = dateFacture;
        this.montant = montant;
        this.creeLe = Instant.now();
        this.creePar = auteur;
    }

    @Embeddable
    public static class Reglement {
        @Column(name = "cle_operation", nullable = false)
        UUID cleOperation;
        @Column(nullable = false, precision = 19, scale = 2)
        BigDecimal montant;
        @Column(name = "date_reglement", nullable = false)
        LocalDate dateReglement;
        @Column(nullable = false, length = 150)
        String reference;
        @Column(name = "enregistre_par", nullable = false, length = 150)
        String auteur;
        @Column(name = "enregistre_le", nullable = false)
        Instant enregistreLe;

        protected Reglement() {
        }

        Reglement(UUID cleOperation, BigDecimal montant, LocalDate dateReglement,
                  String reference, String auteur) {
            this.cleOperation = cleOperation;
            this.montant = montant;
            this.dateReglement = dateReglement;
            this.reference = reference;
            this.auteur = auteur;
            this.enregistreLe = Instant.now();
        }
    }
}