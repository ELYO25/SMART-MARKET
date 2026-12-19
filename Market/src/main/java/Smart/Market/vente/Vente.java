package Smart.Market.vente;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "vente_caisse")
public class Vente {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    UUID cleOperation;

    @Column(nullable = false, unique = true, length = 50, updatable = false)
    String reference;

    @Column(name = "cree_par", nullable = false, length = 150, updatable = false)
    String creePar;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal total;

    @Column(name = "montant_remise", precision = 19, scale = 2, updatable = false)
    BigDecimal montantRemise;

    @Column(name = "motif_remise", length = 500, updatable = false)
    String motifRemise;

    @Column(name = "moyen_paiement", nullable = false, length = 20, updatable = false)
    String moyenPaiement;

    @Column(name = "montant_recu", nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal montantRecu;

    @Column(name = "monnaie_rendue", nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal monnaieRendue;

    @ElementCollection
    @CollectionTable(
            name = "vente_caisse_ligne",
            joinColumns = @JoinColumn(name = "vente_id"))
    @OrderColumn(name = "position")
    List<Ligne> lignes = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            name = "vente_caisse_sortie",
            joinColumns = @JoinColumn(name = "vente_id"))
    @OrderColumn(name = "position")
    List<Sortie> sorties = new ArrayList<>();

    protected Vente() {
    }

    Vente(
            UUID cleOperation,
            String auteur,
            BigDecimal total,
            BigDecimal montantRecu) {
        this.cleOperation = cleOperation;
        this.reference = "V-" + UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
        this.creePar = auteur;
        this.creeLe = Instant.now();
        this.total = total;
        this.moyenPaiement = "ESPECES";
        this.montantRecu = montantRecu;
        this.monnaieRendue = montantRecu.subtract(total);
    }

    @Embeddable
    public static class Ligne {
        @Column(name = "article_id", nullable = false)
        UUID articleId;

        @Column(nullable = false, length = 100)
        String reference;

        @Column(nullable = false, length = 200)
        String designation;

        @Column(nullable = false, length = 50)
        String unite;

        @Column(nullable = false, precision = 19, scale = 3)
        BigDecimal quantite;

        @Column(name = "prix_unitaire", nullable = false, precision = 19, scale = 2)
        BigDecimal prixUnitaire;

        @Column(name = "sous_total", nullable = false, precision = 19, scale = 2)
        BigDecimal sousTotal;

        @Column(name = "remise_ligne", precision = 19, scale = 2)
        BigDecimal remiseLigne;

        protected Ligne() {
        }

        Ligne(
                UUID articleId,
                String reference,
                String designation,
                String unite,
                BigDecimal quantite,
                BigDecimal prixUnitaire,
                BigDecimal sousTotal) {
            this.articleId = articleId;
            this.reference = reference;
            this.designation = designation;
            this.unite = unite;
            this.quantite = quantite;
            this.prixUnitaire = prixUnitaire;
            this.sousTotal = sousTotal;
        }
    }

    @Embeddable
    public static class Sortie {
        @Column(name = "article_id", nullable = false)
        UUID articleId;

        @Column(name = "lot_id")
        UUID lotId;

        @Column(nullable = false, precision = 19, scale = 3)
        BigDecimal quantite;

        @Column(name = "mouvement_id", nullable = false)
        UUID mouvementId;

        protected Sortie() {
        }

        Sortie(
                UUID articleId,
                UUID lotId,
                BigDecimal quantite,
                UUID mouvementId) {
            this.articleId = articleId;
            this.lotId = lotId;
            this.quantite = quantite;
            this.mouvementId = mouvementId;
        }
    }
}