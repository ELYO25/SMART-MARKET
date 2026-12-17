package Smart.Market.catalogue;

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
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(
        name = "conditionnement_article",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"article_id", "nom_normalise"})
)
public class Conditionnement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    private long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false, updatable = false)
    private Article article;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(name = "nom_normalise", nullable = false, length = 100)
    private String nomNormalise;

    @Column(name = "unite_base", nullable = false, length = 50)
    private String uniteBase;

    @Column(name = "quantite_par_conditionnement",
            nullable = false, precision = 19, scale = 3)
    private BigDecimal quantiteParConditionnement;

    @Column(nullable = false)
    private boolean actif;

    protected Conditionnement() {
    }

    Conditionnement(
            Article article,
            String nom,
            String nomNormalise,
            String uniteBase,
            BigDecimal quantiteParConditionnement,
            boolean actif) {
        this.article = article;
        appliquer(nom, nomNormalise, uniteBase, quantiteParConditionnement, actif);
    }

    void appliquer(
            String nom,
            String nomNormalise,
            String uniteBase,
            BigDecimal quantiteParConditionnement,
            boolean actif) {
        this.nom = nom;
        this.nomNormalise = nomNormalise;
        this.uniteBase = uniteBase;
        this.quantiteParConditionnement = quantiteParConditionnement;
        this.actif = actif;
    }

    UUID getId() {
        return id;
    }

    long getVersion() {
        return version;
    }

    Article getArticle() {
        return article;
    }

    String getNom() {
        return nom;
    }

    String getUniteBase() {
        return uniteBase;
    }

    BigDecimal getQuantiteParConditionnement() {
        return quantiteParConditionnement;
    }

    boolean isActif() {
        return actif;
    }
}