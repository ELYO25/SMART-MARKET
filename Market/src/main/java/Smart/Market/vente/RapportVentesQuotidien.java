package Smart.Market.vente;

import java.time.LocalDate;
import java.util.List;

public record RapportVentesQuotidien(
        LocalDate du,
        LocalDate au,
        String fuseauHoraire,
        List<JourVentes> jours) {
}