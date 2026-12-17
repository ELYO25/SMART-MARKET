package Smart.Market.gestion;

import java.time.LocalDate;

public record TableauBord(
        LocalDate du,
        LocalDate au,
        String fuseau,
        VueVentes ventes,
        VueDepenses depenses,
        long articlesSousSeuil,
        long alertesPrix) {
}