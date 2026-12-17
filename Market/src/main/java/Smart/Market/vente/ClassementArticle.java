package Smart.Market.vente;

import java.math.BigDecimal;
import java.util.UUID;

public record ClassementArticle(
        UUID articleId,
        String reference,
        String designation,
        String unite,
        BigDecimal quantite,
        BigDecimal chiffreAffaires) {
}