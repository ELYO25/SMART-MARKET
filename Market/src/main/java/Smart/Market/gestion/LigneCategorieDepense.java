package Smart.Market.gestion;

import java.math.BigDecimal;

public record LigneCategorieDepense(
        CategorieDepense categorie,
        long nombre,
        BigDecimal montant) {
}