package Smart.Market.stock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record AlerteLot(
        UUID lotId,
        String numero,
        LocalDate dateLimite,
        long joursRestants,
        String statut,
        UUID articleId,
        String reference,
        String designation,
        String unite,
        boolean articleActif,
        BigDecimal quantite) {
}