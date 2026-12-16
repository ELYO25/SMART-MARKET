package Smart.Market.achat;

import Smart.Market.catalogue.Article;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "ligne_commande")
public class LigneCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commande_id", nullable = false, updatable = false)
    private Commande commande;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false, updatable = false)
    private Article article;

    @Column(nullable = false, updatable = false)
    private int position;

    @Column(name = "article_reference", nullable = false, length = 100, updatable = false)
    private String articleReference;

    @Column(name = "article_designation", nullable = false, length = 200, updatable = false)
    private String articleDesignation;

    @Column(name = "unite_base", nullable = false, length = 50, updatable = false)
    private String uniteBase;

    @Column(nullable = false, length = 100, updatable = false)
    private String conditionnement;

    @Column(nullable = false, precision = 19, scale = 3, updatable = false)
    private BigDecimal quantite;

    @Column(name = "quantite_par_conditionnement",
            nullable = false, precision = 19, scale = 3, updatable = false)
    private BigDecimal quantiteParConditionnement;

    @Column(name = "quantite_base",
            nullable = false, precision = 19, scale = 3, updatable = false)
    private BigDecimal quantiteBase;

    @Column(name = "prix_unitaire",
            nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal prixUnitaire;

    @Column(name = "sous_total",
            nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal sousTotal;

    protected LigneCommande() {
    }

    public LigneCommande(
            Article article,
            int position,
            String conditionnement,
            BigDecimal quantite,
            BigDecimal quantiteParConditionnement,
            BigDecimal quantiteBase,
            BigDecimal prixUnitaire,
            BigDecimal sousTotal) {
        this.article = article;
        this.position = position;
        this.articleReference = article.getReference();
        this.articleDesignation = article.getDesignation();
        this.uniteBase = article.getUnite();
        this.conditionnement = conditionnement;
        this.quantite = quantite;
        this.quantiteParConditionnement = quantiteParConditionnement;
        this.quantiteBase = quantiteBase;
        this.prixUnitaire = prixUnitaire;
        this.sousTotal = sousTotal;
    }

    void attacher(Commande commande) {
        this.commande = commande;
    }

    public UUID getId() {
        return id;
    }

    public Article getArticle() {
        return article;
    }

    public String getArticleReference() {
        return articleReference;
    }

    public String getArticleDesignation() {
        return articleDesignation;
    }

    public String getUniteBase() {
        return uniteBase;
    }

    public String getConditionnement() {
        return conditionnement;
    }

    public BigDecimal getQuantite() {
        return quantite;
    }

    public BigDecimal getQuantiteParConditionnement() {
        return quantiteParConditionnement;
    }

    public BigDecimal getQuantiteBase() {
        return quantiteBase;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public BigDecimal getSousTotal() {
        return sousTotal;
    }
}