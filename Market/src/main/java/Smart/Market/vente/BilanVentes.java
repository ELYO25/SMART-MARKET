package Smart.Market.vente;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BilanVentes(
        LocalDate du,
        LocalDate au,
        String fuseauHoraire,
        long nombreVentes,
        BigDecimal montantVentes,
        long nombreAnnulations,
        BigDecimal montantAnnulations,
        BigDecimal variationTheorique) {
}