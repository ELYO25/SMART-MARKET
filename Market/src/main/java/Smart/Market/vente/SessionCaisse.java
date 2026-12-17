package Smart.Market.vente;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "session_caisse")
public class SessionCaisse {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "cle_ouverture", nullable = false, unique = true, updatable = false)
    UUID cleOuverture;

    @Column(name = "caisse_ouverte", unique = true, length = 30)
    String caisseOuverte;

    @Column(name = "ouvert_le", nullable = false, updatable = false)
    Instant ouvertLe;

    @Column(name = "ouvert_par", nullable = false, length = 150, updatable = false)
    String ouvertPar;

    @Column(name = "fond_initial", nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal fondInitial;

    @Column(name = "ferme_le")
    Instant fermeLe;

    @Column(name = "ferme_par", length = 150)
    String fermePar;

    @Column(name = "montant_compte", precision = 19, scale = 2)
    BigDecimal montantCompte;

    protected SessionCaisse() {}

    SessionCaisse(UUID cle, BigDecimal fond, String auteur) {
        cleOuverture = cle;
        caisseOuverte = "PRINCIPALE";
        ouvertLe = Instant.now();
        ouvertPar = auteur;
        fondInitial = fond;
    }

    public UUID getId() { return id; }
}