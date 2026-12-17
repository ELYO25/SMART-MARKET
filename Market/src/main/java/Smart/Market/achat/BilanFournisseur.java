package Smart.Market.achat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record BilanFournisseur(
        UUID fournisseurId,
        String fournisseur,
        LocalDate du,
        LocalDate au,
        String fuseau,
        long brouillons,
        long approuvees,
        BigDecimal montantApprouve,
        List<VolumeFournisseur> volumes) {
}