package Smart.Market.stock;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LigneJournalStock(
        UUID mouvementId,
        UUID cleOperation,
        UUID articleId,
        String reference,
        String designation,
        UUID lotId,
        String numeroLot,
        MouvementStock.Type type,
        BigDecimal variation,
        String motif,
        String auteur,
        Instant creeLe) {
}