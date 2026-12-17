package Smart.Market.intelligence;

import Smart.Market.catalogue.Article;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface PrevisionRepository extends Repository<Article, UUID> {

    interface VenteParUnite {
        UUID getArticleId();
        String getUnite();
        BigDecimal getQuantite();
    }

    @Query("select a from Article a "
            + "where a.actif = true "
            + "order by a.reference asc, a.id asc")
    Page<Article> articlesActifs(Pageable page);

    @Query("select l.articleId as articleId, l.unite as unite, "
            + "sum(l.quantite) as quantite "
            + "from Vente v join v.lignes l "
            + "where v.creeLe >= :debut and v.creeLe < :fin "
            + "and l.articleId in :articleIds "
            + "and not exists ("
            + "select r.id from RetourVente r where r.venteId = v.id"
            + ") "
            + "group by l.articleId, l.unite")
    List<VenteParUnite> ventes(
            @Param("debut") Instant debut,
            @Param("fin") Instant fin,
            @Param("articleIds") List<UUID> articleIds);
}