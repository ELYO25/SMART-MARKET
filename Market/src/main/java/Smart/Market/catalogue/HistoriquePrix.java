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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "historique_prix")
public class HistoriquePrix {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false, updatable = false)
    private Article article;

    @Column(name = "prix_vente", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal prixVente;

    @Column(name = "cout_achat", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal coutAchat;

    @Column(name = "modifie_le", nullable = false, updatable = false)
    private Instant modifieLe;

    @Column(nullable = false, length = 150, updatable = false)
    private String auteur;

    protected HistoriquePrix() {
    }

    public HistoriquePrix(Article article, String auteur) {
        this.article = article;
        this.prixVente = article.getPrixVente();
        this.coutAchat = article.getCoutAchat();
        this.modifieLe = Instant.now();
        this.auteur = auteur;
    }

    public UUID getId() {
        return id;
    }

    public BigDecimal getPrixVente() {
        return prixVente;
    }

    public BigDecimal getCoutAchat() {
        return coutAchat;
    }

    public Instant getModifieLe() {
        return modifieLe;
    }

    public String getAuteur() {
        return auteur;
    }
}