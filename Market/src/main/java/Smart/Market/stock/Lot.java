package Smart.Market.stock;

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
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "lot",
        uniqueConstraints = @UniqueConstraint(columnNames = {"article_id", "numero"})
)
public class Lot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false, updatable = false)
    private Article article;

    @Column(nullable = false, length = 100, updatable = false)
    private String numero;

    @Column(name = "date_limite", updatable = false)
    private LocalDate dateLimite;

    protected Lot() {
    }

    public Lot(Article article, String numero, LocalDate dateLimite) {
        this.article = article;
        this.numero = numero;
        this.dateLimite = dateLimite;
    }

    public UUID getId() {
        return id;
    }

    public Article getArticle() {
        return article;
    }

    public String getNumero() {
        return numero;
    }

    public LocalDate getDateLimite() {
        return dateLimite;
    }
}