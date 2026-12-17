package Smart.Market.achat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DemandeFacture(
        UUID cleOperation,
        UUID commandeId,
        String numero,
        LocalDate dateFacture,
        BigDecimal montant) {
}