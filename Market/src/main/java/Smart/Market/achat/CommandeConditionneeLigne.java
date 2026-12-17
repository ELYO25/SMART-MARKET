package Smart.Market.achat;

import java.math.BigDecimal;
import java.util.UUID;

public record CommandeConditionneeLigne(
        UUID articleId,
        UUID conditionnementId,
        Long versionConditionnement,
        BigDecimal quantite,
        BigDecimal prixUnitaire) {
}