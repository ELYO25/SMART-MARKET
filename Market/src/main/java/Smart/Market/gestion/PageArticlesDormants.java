package Smart.Market.gestion;

import java.time.Instant;
import java.util.List;

public record PageArticlesDormants(
        Instant reference,
        Instant depuis,
        int jours,
        List<ArticleDormant> articles,
        int page,
        int taille,
        long total) {
}