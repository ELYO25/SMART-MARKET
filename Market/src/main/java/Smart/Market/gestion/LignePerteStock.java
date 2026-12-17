package Smart.Market.gestion;

import Smart.Market.stock.MouvementStock;
import java.math.BigDecimal;
import java.util.UUID;

public record LignePerteStock(
        UUID articleId,
        String reference,
        String designation,
        String unite,
        MouvementStock.Type type,
        long nombre,
        BigDecimal quantite,
        BigDecimal coutAchat,
        BigDecimal valeurIndicative) {
}