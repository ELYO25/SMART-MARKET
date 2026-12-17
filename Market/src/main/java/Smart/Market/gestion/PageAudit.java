package Smart.Market.gestion;

import java.time.LocalDate;
import java.util.List;

public record PageAudit(
        LocalDate du,
        LocalDate au,
        String fuseau,
        List<LigneAudit> entrees,
        int page,
        int taille,
        long total) {
}