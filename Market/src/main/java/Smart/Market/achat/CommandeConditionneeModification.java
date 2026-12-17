package Smart.Market.achat;

import java.util.List;
import java.util.UUID;

public record CommandeConditionneeModification(
        UUID fournisseurId,
        String remarque,
        Long version,
        List<CommandeConditionneeLigne> lignes) {
}