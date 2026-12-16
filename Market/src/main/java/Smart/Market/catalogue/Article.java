package Smart.Market.catalogue;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "article")
public class Article {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    private long version;

    @Column(nullable = false, unique = true, length = 100)
    private String reference;

    @Column(nullable = false, length = 200)
    private String designation;

    @Column(nullable = false, length = 50)
    private String unite;

    @Column(name = "prix_vente", nullable = false, precision = 19, scale = 2)
    private BigDecimal prixVente;

    @Column(name = "cout_achat", nullable = false, precision = 19, scale = 2)
    private BigDecimal coutAchat;

    @Column(nullable = false)
    private boolean actif = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categorie_id", nullable = false)
    private Categorie categorie;

    @ElementCollection
    @CollectionTable(
            name = "article_code_barres",
            joinColumns = @JoinColumn(name = "article_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = "code")
    )
    @Column(name = "code", nullable = false, length = 128)
    private Set<String> codesBarres = new HashSet<>();

    protected Article() {
    }

    public Article(
            String reference,
            String designation,
            String unite,
            BigDecimal prixVente,
            BigDecimal coutAchat,
            Categorie categorie,
            Set<String> codesBarres) {
        appliquer(reference, designation, unite, prixVente, coutAchat,
                categorie, codesBarres, true);
    }

    public void appliquer(
            String reference,
            String designation,
            String unite,
            BigDecimal prixVente,
            BigDecimal coutAchat,
            Categorie categorie,
            Set<String> codesBarres,
            boolean actif) {
        this.reference = reference;
        this.designation = designation;
        this.unite = unite;
        this.prixVente = prixVente;
        this.coutAchat = coutAchat;
        this.categorie = categorie;
        this.actif = actif;
        this.codesBarres.clear();
        this.codesBarres.addAll(codesBarres);
    }

    public UUID getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    public String getReference() {
        return reference;
    }

    public String getDesignation() {
        return designation;
    }

    public String getUnite() {
        return unite;
    }

    public BigDecimal getPrixVente() {
        return prixVente;
    }

    public BigDecimal getCoutAchat() {
        return coutAchat;
    }

    public boolean isActif() {
        return actif;
    }

    public Categorie getCategorie() {
        return categorie;
    }

    public Set<String> getCodesBarres() {
        return Collections.unmodifiableSet(codesBarres);
    }
}