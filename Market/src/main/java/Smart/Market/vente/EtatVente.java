package Smart.Market.vente;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EtatVente(
        UUID id,
        String reference,
        String creePar,
        Instant creeLe,
        BigDecimal total,
        boolean annulee,
        Instant annuleeLe,
        String annuleePar) {
}