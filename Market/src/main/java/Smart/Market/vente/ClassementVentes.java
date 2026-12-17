package Smart.Market.vente;

import java.time.LocalDate;
import java.util.List;

public record ClassementVentes(
        LocalDate du,
        LocalDate au,
        String fuseau,
        int limite,
        List<ClassementArticle> articles) {
}