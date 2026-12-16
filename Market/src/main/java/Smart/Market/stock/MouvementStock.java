package Smart.Market.stock;

import Smart.Market.catalogue.Article;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "mouvement_stock",
        indexes = {
                @Index(name = "idx_mouvement_stock_article", columnList = "article_id"),
                @Index(name = "idx_mouvement_stock_lot", columnList = "lot_id")
        }
)
public class MouvementStock {

    public enum Type {
        STOCK_INITIAL,
        AJUSTEMENT_POSITIF,
        AJUSTEMENT_NEGATIF,
        PERTE,
        CASSE,
        PEREMPTION;

        public boolean estEntree() {
            return this == STOCK_INITIAL || this == AJUSTEMENT_POSITIF;
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    private UUID cleOperation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false, updatable = false)
    private Article article;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lot_id", updatable = false)
    private Lot lot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40, updatable = false)
    private Type type;

    @Column(nullable = false, precision = 19, scale = 3, updatable = false)
    private BigDecimal variation;

    @Column(nullable = false, length = 500, updatable = false)
    private String motif;

    @Column(nullable = false, length = 150, updatable = false)
    private String auteur;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private Instant creeLe;

    protected MouvementStock() {
    }

    public MouvementStock(
            UUID cleOperation,
            Article article,
            Lot lot,
            Type type,
            BigDecimal variation,
            String motif,
            String auteur) {
        this.cleOperation = cleOperation;
        this.article = article;
        this.lot = lot;
        this.type = type;
        this.variation = variation;
        this.motif = motif;
        this.auteur = auteur;
        this.creeLe = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getCleOperation() {
        return cleOperation;
    }

    public Article getArticle() {
        return article;
    }

    public Lot getLot() {
        return lot;
    }

    public Type getType() {
        return type;
    }

    public BigDecimal getVariation() {
        return variation;
    }

    public String getMotif() {
        return motif;
    }

    public String getAuteur() {
        return auteur;
    }

    public Instant getCreeLe() {
        return creeLe;
    }
}