package Smart.Market.achat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DemandeFacture(
        UUID cleOperation,
        UUID commandeId,
        String numero,
        LocalDate dateFacture,
        BigDecimal montant,
        LocalDate dateEcheance) {
    public DemandeFacture(UUID cleOperation, UUID commandeId, String numero,
                          LocalDate dateFacture, BigDecimal montant) {
        this(cleOperation, commandeId, numero, dateFacture, montant, null);
    }
}