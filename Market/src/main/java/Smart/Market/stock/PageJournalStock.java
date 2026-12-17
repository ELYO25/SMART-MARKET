package Smart.Market.stock;

import java.time.LocalDate;
import java.util.List;

public record PageJournalStock(
        LocalDate du,
        LocalDate au,
        String fuseau,
        List<LigneJournalStock> mouvements,
        int page,
        int taille,
        long total) {
}