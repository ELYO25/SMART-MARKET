package Smart.Market.gestion;

import java.math.BigDecimal;
import java.util.UUID;

public record AlertePrix(
        UUID articleId,
        String reference,
        String designation,
        String unite,
        BigDecimal prixVente,
        BigDecimal coutAchat,
        BigDecimal perteUnitaire) {
}