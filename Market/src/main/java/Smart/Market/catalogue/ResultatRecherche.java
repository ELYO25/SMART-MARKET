package Smart.Market.catalogue;

import java.math.BigDecimal;
import java.util.UUID;

public record ResultatRecherche(
        UUID id,
        String reference,
        String designation,
        String unite,
        BigDecimal prixVente) {
}