package Smart.Market.vente;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "encaissement_caisse")
public class EncaissementCaisse {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false, updatable = false)
    SessionCaisse session;

    @Column(name = "vente_id", nullable = false, unique = true, updatable = false)
    UUID venteId;

    @Column(name = "vente_reference", nullable = false, length = 50, updatable = false)
    String venteReference;

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal montant;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    @Column(name = "auteur", nullable = false, length = 150, updatable = false)
    String auteur;

    protected EncaissementCaisse() {}

    EncaissementCaisse(
            SessionCaisse session,
            VenteService.VenteDto vente,
            String auteur) {
        this.session = session;
        this.venteId = vente.id();
        this.venteReference = vente.reference();
        this.montant = vente.total();
        this.creeLe = Instant.now();
        this.auteur = auteur;
    }
}