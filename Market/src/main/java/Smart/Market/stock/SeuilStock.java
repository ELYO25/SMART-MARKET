package Smart.Market.stock;

import Smart.Market.catalogue.Article;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "seuil_stock")
public class SeuilStock {

    @Id
    @Column(name = "article_id")
    private UUID articleId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id")
    private Article article;

    @Column(name = "seuil_minimum", nullable = false, precision = 19, scale = 3)
    private BigDecimal seuilMinimum;

    protected SeuilStock() {
    }

    public SeuilStock(Article article, BigDecimal seuilMinimum) {
        this.article = article;
        this.seuilMinimum = seuilMinimum;
    }

    public BigDecimal getSeuilMinimum() {
        return seuilMinimum;
    }

    public void setSeuilMinimum(BigDecimal seuilMinimum) {
        this.seuilMinimum = seuilMinimum;
    }
}