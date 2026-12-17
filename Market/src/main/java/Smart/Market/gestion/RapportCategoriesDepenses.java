package Smart.Market.gestion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RapportCategoriesDepenses(
        LocalDate du,
        LocalDate au,
        List<LigneCategorieDepense> categories,
        long nombre,
        BigDecimal montant) {
}