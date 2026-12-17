package Smart.Market.catalogue;

import java.util.List;

public record PageRecherche(
        List<ResultatRecherche> articles,
        int page,
        int taille,
        long total) {
}