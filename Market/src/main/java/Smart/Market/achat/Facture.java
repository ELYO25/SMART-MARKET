package Smart.Market.achat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal montant;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    @Column(name = "cree_par", nullable = false, length = 150, updatable = false)
    String creePar;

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
}