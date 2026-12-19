package Smart.Market.intelligence;

import java.time.LocalDate;
import java.util.List;

public record Insight(
        LocalDate dateReference,
        LocalDate dateLimite,
        int jours,
        List<Alerte> alertes,
        int page,
        int taille,
        long total) {
}