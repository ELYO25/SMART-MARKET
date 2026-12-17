package Smart.Market.gestion;

import java.math.BigDecimal;

public record VueVentes(
        long nombreVentes,
        BigDecimal montantVentes,
        long nombreAnnulations,
        BigDecimal montantAnnulations,
        BigDecimal variationTheorique) {
}