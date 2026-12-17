package Smart.Market.gestion;

import java.math.BigDecimal;
import java.util.UUID;

public record EtatStockArticle(
        UUID articleId,
        String reference,
        String designation,
        String unite,
        boolean actif,
        BigDecimal quantite,
        BigDecimal coutAchat,
        BigDecimal valeurIndicative) {
}