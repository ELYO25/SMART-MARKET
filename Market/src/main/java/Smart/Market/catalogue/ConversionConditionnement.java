package Smart.Market.catalogue;

import java.math.BigDecimal;
import java.util.UUID;

public record ConversionConditionnement(
        UUID conditionnementId,
        long version,
        String nom,
        String uniteBase,
        BigDecimal quantiteParConditionnement,
        BigDecimal quantiteConditionnements,
        BigDecimal quantiteBase) {
}