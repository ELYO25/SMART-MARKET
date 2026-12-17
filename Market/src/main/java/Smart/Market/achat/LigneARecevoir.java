package Smart.Market.achat;

import java.math.BigDecimal;
import java.util.UUID;

public record LigneARecevoir(
        UUID commandeId,
        String commandeReference,
        String fournisseur,
        UUID ligneId,
        UUID articleId,
        String articleReference,
        String designation,
        String unite,
        BigDecimal quantiteCommandee,
        BigDecimal quantiteRecue,
        BigDecimal quantiteRestante) {
}