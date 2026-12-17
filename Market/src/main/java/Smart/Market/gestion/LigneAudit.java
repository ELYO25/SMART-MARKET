package Smart.Market.gestion;

import java.time.Instant;
import java.util.UUID;

public record LigneAudit(
        UUID id,
        Instant creeLe,
        String acteur,
        String action,
        String typeEntite,
        String identifiantEntite,
        String details) {
}