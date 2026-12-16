package Smart.Market.achat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "fournisseur")
public class Fournisseur {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    private long version;

    @Column(nullable = false, length = 150)
    private String nom;

    @Column(name = "nom_normalise", nullable = false, unique = true, length = 150)
    private String nomNormalise;

    @Column(length = 40)
    private String telephone;

    @Column(length = 254)
    private String email;

    @Column(length = 500)
    private String adresse;

    @Column(name = "delai_livraison_jours")
    private Integer delaiLivraisonJours;

    @Column(name = "montant_minimum_commande", precision = 19, scale = 2)
    private BigDecimal montantMinimumCommande;

    @Column(nullable = false)
    private boolean actif;

    protected Fournisseur() {
    }

    public Fournisseur(
            String nom,
            String nomNormalise,
            String telephone,
            String email,
            String adresse,
            Integer delaiLivraisonJours,
            BigDecimal montantMinimumCommande,
            boolean actif) {
        appliquer(nom, nomNormalise, telephone, email, adresse,
                delaiLivraisonJours, montantMinimumCommande, actif);
    }

    public void appliquer(
            String nom,
            String nomNormalise,
            String telephone,
            String email,
            String adresse,
            Integer delaiLivraisonJours,
            BigDecimal montantMinimumCommande,
            boolean actif) {
        this.nom = nom;
        this.nomNormalise = nomNormalise;
        this.telephone = telephone;
        this.email = email;
        this.adresse = adresse;
        this.delaiLivraisonJours = delaiLivraisonJours;
        this.montantMinimumCommande = montantMinimumCommande;
        this.actif = actif;
    }

    public UUID getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    public String getNom() {
        return nom;
    }

    public String getTelephone() {
        return telephone;
    }

    public String getEmail() {
        return email;
    }

    public String getAdresse() {
        return adresse;
    }

    public Integer getDelaiLivraisonJours() {
        return delaiLivraisonJours;
    }

    public BigDecimal getMontantMinimumCommande() {
        return montantMinimumCommande;
    }

    public boolean isActif() {
        return actif;
    }
}