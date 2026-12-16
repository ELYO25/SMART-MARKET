package Smart.Market.stock;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "inventaire_stock")
public class Inventaire {
    public enum Statut { BROUILLON, VALIDE, ANNULE }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Version
    long version;

    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    UUID cleOperation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    Statut statut;

    @Column(name = "cree_par", nullable = false, length = 150, updatable = false)
    String creePar;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    @Column(name = "termine_par", length = 150)
    String terminePar;

    @Column(name = "termine_le")
    Instant termineLe;

    @ElementCollection
    @CollectionTable(
            name = "inventaire_stock_ligne",
            joinColumns = @JoinColumn(name = "inventaire_id"))
    @OrderColumn(name = "position")
    List<Ligne> lignes = new ArrayList<>();

    protected Inventaire() {
    }

    Inventaire(UUID cleOperation, String auteur) {
        this.cleOperation = cleOperation;
        this.creePar = auteur;
        this.creeLe = Instant.now();
        this.statut = Statut.BROUILLON;
    }

    @Embeddable
    public static class Ligne {
        @Column(name = "article_id", nullable = false)
        UUID articleId;

        @Column(name = "lot_id")
        UUID lotId;

        @Column(name = "stock_initial", nullable = false, precision = 19, scale = 3)
        BigDecimal stockInitial;

        @Column(name = "mouvements_initiaux", nullable = false)
        long mouvementsInitiaux;

        @Column(name = "quantite_comptee", precision = 19, scale = 3)
        BigDecimal quantiteComptee;

        @Column(name = "mouvement_id")
        UUID mouvementId;

        protected Ligne() {
        }

        Ligne(
                UUID articleId,
                UUID lotId,
                BigDecimal stockInitial,
                long mouvementsInitiaux) {
            this.articleId = articleId;
            this.lotId = lotId;
            this.stockInitial = stockInitial;
            this.mouvementsInitiaux = mouvementsInitiaux;
        }
    }
}