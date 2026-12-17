package Smart.Market.vente;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "mouvement_caisse")
public class MouvementCaisse {
    public enum Type { ENTREE, SORTIE }

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    UUID cleOperation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false, updatable = false)
    SessionCaisse session;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    Type type;

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal montant;

    @Column(nullable = false, length = 500, updatable = false)
    String motif;

    @Column(name = "cree_par", nullable = false, length = 150, updatable = false)
    String creePar;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    protected MouvementCaisse() {}

    MouvementCaisse(UUID cle, SessionCaisse session, Type type,
                    BigDecimal montant, String motif, String auteur) {
        this.cleOperation = cle;
        this.session = session;
        this.type = type;
        this.montant = montant;
        this.motif = motif;
        this.creePar = auteur;
        this.creeLe = Instant.now();
    }
}