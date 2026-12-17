package Smart.Market.achat;

import java.math.BigDecimal;

public record VolumeFournisseur(
        String unite,
        BigDecimal quantiteCommandee,
        BigDecimal quantiteRecue,
        BigDecimal quantiteRestante) {
}