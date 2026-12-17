package Smart.Market.gestion;

import java.math.BigDecimal;
import java.util.List;

public record PageEtatStock(
        List<EtatStockArticle> articles,
        int page,
        int taille,
        long total,
        BigDecimal valeurIndicativeTotale) {
}