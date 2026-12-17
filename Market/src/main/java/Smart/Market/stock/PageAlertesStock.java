package Smart.Market.stock;

import java.time.LocalDate;
import java.util.List;

public record PageAlertesStock(
        LocalDate dateReference,
        LocalDate dateLimite,
        int jours,
        List<AlerteLot> alertes,
        int page,
        int taille,
        long total) {
}