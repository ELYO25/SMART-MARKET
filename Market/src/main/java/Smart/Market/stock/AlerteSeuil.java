package Smart.Market.stock;

import java.math.BigDecimal;
import java.util.UUID;

public record AlerteSeuil(
        UUID articleId,
        String reference,
        String designation,
        String unite,
        BigDecimal seuilMinimum,
        BigDecimal quantite,
        String statut) {
}