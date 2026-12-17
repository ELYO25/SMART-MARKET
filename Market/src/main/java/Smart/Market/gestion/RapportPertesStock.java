package Smart.Market.gestion;

import java.time.LocalDate;
import java.util.List;

public record RapportPertesStock(
        LocalDate du,
        LocalDate au,
        String fuseau,
        int limite,
        List<LignePerteStock> pertes) {
}