package Smart.Market.catalogue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "categorie")
public class Categorie {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(name = "nom_normalise", nullable = false, unique = true, length = 100)
    private String nomNormalise;

    @Column(nullable = false)
    private boolean actif = true;

    protected Categorie() {
    }

    public Categorie(String nom) {
        if (nom == null || nom.isBlank() || nom.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Le nom de la catégorie doit contenir entre 1 et 100 caractères.");
        }

        this.nom = nom.trim();
        this.nomNormalise = this.nom.toLowerCase(Locale.ROOT);
    }

    public UUID getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public boolean isActif() {
        return actif;
    }
}