package Smart.Market.vente;

import java.math.BigDecimal;
import java.time.LocalDate;

public record JourVentes(
        LocalDate date,
        long nombreVentes,
        BigDecimal montantVentes,
        long nombreAnnulations,
        BigDecimal montantAnnulations,
        BigDecimal variationTheorique) {
}