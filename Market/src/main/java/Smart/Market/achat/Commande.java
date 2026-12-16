package Smart.Market.achat;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "commande_achat")
public class Commande {

    public enum Statut {
        BROUILLON,
        APPROUVEE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    private long version;

    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    private UUID cleOperation;

    @Column(nullable = false, unique = true, length = 50, updatable = false)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    private Fournisseur fournisseur;

    @Column(name = "fournisseur_nom", nullable = false, length = 150)
    private String fournisseurNom;

    @Column(name = "minimum_commande", precision = 19, scale = 2)
    private BigDecimal minimumCommande;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Statut statut;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal total;

    @Column(length = 1000)
    private String remarque;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private Instant creeLe;

    @Column(name = "cree_par", nullable = false, length = 150, updatable = false)
    private String creePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    @Column(name = "approuve_le")
    private Instant approuveLe;

    @Column(name = "approuve_par", length = 150)
    private String approuvePar;

    @OneToMany(mappedBy = "commande", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<LigneCommande> lignes = new ArrayList<>();

    protected Commande() {
    }

    public Commande(
            UUID cleOperation,
            Fournisseur fournisseur,
            String remarque,
            List<LigneCommande> lignes,
            BigDecimal total,
            String auteur) {
        this.cleOperation = cleOperation;
        this.reference = "BC-" + UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
        this.statut = Statut.BROUILLON;
        this.creeLe = Instant.now();
        this.modifieLe = this.creeLe;
        this.creePar = auteur;
        remplacer(fournisseur, remarque, lignes, total);
    }

    public void remplacer(
            Fournisseur fournisseur,
            String remarque,
            List<LigneCommande> nouvellesLignes,
            BigDecimal total) {
        this.fournisseur = fournisseur;
        this.fournisseurNom = fournisseur.getNom();
        this.minimumCommande = fournisseur.getMontantMinimumCommande();
        this.remarque = remarque;
        this.total = total;
        this.modifieLe = Instant.now();

        this.lignes.clear();
        for (LigneCommande ligne : nouvellesLignes) {
            ligne.attacher(this);
            this.lignes.add(ligne);
        }
    }

    public void approuver(String auteur) {
        this.fournisseurNom = fournisseur.getNom();
        this.minimumCommande = fournisseur.getMontantMinimumCommande();
        this.statut = Statut.APPROUVEE;
        this.approuveLe = Instant.now();
        this.approuvePar = auteur;
        this.modifieLe = this.approuveLe;
    }

    public UUID getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    public UUID getCleOperation() {
        return cleOperation;
    }

    public String getReference() {
        return reference;
    }

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    public String getFournisseurNom() {
        return fournisseurNom;
    }

    public BigDecimal getMinimumCommande() {
        return minimumCommande;
    }

    public Statut getStatut() {
        return statut;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getRemarque() {
        return remarque;
    }

    public Instant getCreeLe() {
        return creeLe;
    }

    public String getCreePar() {
        return creePar;
    }

    public Instant getApprouveLe() {
        return approuveLe;
    }

    public String getApprouvePar() {
        return approuvePar;
    }

    public List<LigneCommande> getLignes() {
        return Collections.unmodifiableList(lignes);
    }
}