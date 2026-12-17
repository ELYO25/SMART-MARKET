package Smart.Market.gestion;

import Smart.Market.catalogue.Article;
import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface RapportStockRepository extends Repository<Article, UUID> {

    interface ArticleStock {
        UUID getArticleId();
        String getReference();
        String getDesignation();
        String getUnite();
        boolean getActif();
        BigDecimal getQuantite();
        BigDecimal getCoutAchat();
    }

    @Query(
            value = "select a.id as articleId, a.reference as reference, "
                    + "a.designation as designation, a.unite as unite, "
                    + "a.actif as actif, a.coutAchat as coutAchat, "
                    + "coalesce(sum(m.variation), 0) as quantite "
                    + "from Article a left join MouvementStock m on m.article = a "
                    + "group by a.id, a.reference, a.designation, a.unite, a.actif, a.coutAchat "
                    + "order by a.reference asc, a.id asc",
            countQuery = "select count(a) from Article a")
    Page<ArticleStock> articles(Pageable page);

    @Query("select coalesce(sum(m.variation * m.article.coutAchat), 0) "
            + "from MouvementStock m")
    BigDecimal valeurIndicativeTotale();
}