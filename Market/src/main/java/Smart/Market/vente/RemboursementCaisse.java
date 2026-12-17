package Smart.Market.vente;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "remboursement_caisse")
public class RemboursementCaisse {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    UUID cleOperation;

    @Column(name = "vente_id", nullable = false, unique = true, updatable = false)
    UUID venteId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false, updatable = false)
    SessionCaisse session;

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal montant;

    @Column(nullable = false, length = 150, updatable = false)
    String auteur;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    protected RemboursementCaisse() {}

    RemboursementCaisse(
            UUID cle,
            UUID vente,
            SessionCaisse session,
            BigDecimal montant,
            String auteur) {
        this.cleOperation = cle;
        this.venteId = vente;
        this.session = session;
        this.montant = montant;
        this.auteur = auteur;
        this.creeLe = Instant.now();
    }
}