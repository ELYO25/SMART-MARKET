package Smart.Market.achat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record FactureDto(
        UUID id,
        UUID cleOperation,
        UUID commandeId,
        String commandeReference,
        UUID fournisseurId,
        String fournisseur,
        String numero,
        LocalDate dateFacture,
        BigDecimal montant,
        Instant creeLe,
        String creePar,
        LocalDate dateEcheance) {
}