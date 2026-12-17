package Smart.Market.achat;

import java.util.List;
import java.util.UUID;

public record CommandeConditionneeCreation(
        UUID cleOperation,
        UUID fournisseurId,
        String remarque,
        List<CommandeConditionneeLigne> lignes) {
}