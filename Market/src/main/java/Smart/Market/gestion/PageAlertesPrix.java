package Smart.Market.gestion;

import java.util.List;

public record PageAlertesPrix(
        List<AlertePrix> alertes,
        int page,
        int taille,
        long total) {
}