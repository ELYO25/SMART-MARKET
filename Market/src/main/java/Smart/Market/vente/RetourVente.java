package Smart.Market.vente;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "annulation_vente")
public class RetourVente {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "vente_id", nullable = false, unique = true, updatable = false)
    UUID venteId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vente_id", insertable = false, updatable = false)
    Vente vente;

    @Column(name = "vente_reference", nullable = false, length = 50, updatable = false)
    String venteReference;

    @Column(nullable = false, length = 500, updatable = false)
    String motif;

    @Column(nullable = false, length = 150, updatable = false)
    String auteur;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    @Column(
            name = "montant_a_rembourser",
            nullable = false,
            precision = 19,
            scale = 2,
            updatable = false)
    BigDecimal montantARembourser;

    @ElementCollection
    @CollectionTable(
            name = "annulation_vente_mouvement",
            joinColumns = @JoinColumn(name = "annulation_id"))
    @OrderColumn(name = "position")
    List<Mouvement> mouvements = new ArrayList<>();

    protected RetourVente() {
    }

    RetourVente(Vente vente, String motif, String auteur) {
        this.vente = vente;
        this.venteId = vente.id;
        this.venteReference = vente.reference;
        this.motif = motif;
        this.auteur = auteur;
        this.creeLe = Instant.now();
        this.montantARembourser = vente.total;
    }

    @Embeddable
    public static class Mouvement {

        @Column(name = "article_id", nullable = false)
        UUID articleId;

        @Column(name = "lot_id")
        UUID lotId;

        @Column(nullable = false, precision = 19, scale = 3)
        BigDecimal quantite;

        @Column(name = "mouvement_id", nullable = false)
        UUID mouvementId;

        protected Mouvement() {
        }

        Mouvement(
                UUID articleId,
                UUID lotId,
                BigDecimal quantite,
                UUID mouvementId) {
            this.articleId = articleId;
            this.lotId = lotId;
            this.quantite = quantite;
            this.mouvementId = mouvementId;
        }
    }
}