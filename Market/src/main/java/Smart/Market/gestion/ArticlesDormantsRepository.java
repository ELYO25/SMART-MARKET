package Smart.Market.gestion;

import Smart.Market.catalogue.Article;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ArticlesDormantsRepository extends Repository<Article, UUID> {

    interface ArticleStock {
        UUID getArticleId();
        String getReference();
        String getDesignation();
        String getUnite();
        boolean getActif();
        BigDecimal getQuantite();
        BigDecimal getCoutAchat();
    }

    String SANS_VENTE = "not exists ("
            + "select v.id from Vente v join v.lignes l "
            + "where l.articleId = a.id and v.creeLe >= :depuis "
            + "and not exists (select r.id from RetourVente r where r.venteId = v.id))";

    @Query(
            value = "select a.id as articleId, a.reference as reference, "
                    + "a.designation as designation, a.unite as unite, "
                    + "a.actif as actif, a.coutAchat as coutAchat, "
                    + "coalesce(sum(m.variation), 0) as quantite "
                    + "from Article a left join MouvementStock m on m.article = a "
                    + "where " + SANS_VENTE + " "
                    + "group by a.id, a.reference, a.designation, a.unite, "
                    + "a.actif, a.coutAchat "
                    + "having coalesce(sum(m.variation), 0) > 0 "
                    + "order by a.reference asc, a.id asc",
            countQuery = "select count(a) from Article a "
                    + "where (select coalesce(sum(m.variation), 0) "
                    + "from MouvementStock m where m.article = a) > 0 "
                    + "and " + SANS_VENTE)
    Page<ArticleStock> chercher(@Param("depuis") Instant depuis, Pageable page);
}