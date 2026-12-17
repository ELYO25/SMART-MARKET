package Smart.Market.stock;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface SeuilStockRepository extends Repository<SeuilStock, UUID> {

    Optional<SeuilStock> findById(UUID articleId);

    interface ArticleSousSeuil {
        UUID getArticleId();
        String getReference();
        String getDesignation();
        String getUnite();
        BigDecimal getSeuilMinimum();
        BigDecimal getQuantite();
    }

    @Query(
            value = "select a.id as articleId, a.reference as reference, "
                    + "a.designation as designation, a.unite as unite, "
                    + "s.seuilMinimum as seuilMinimum, "
                    + "coalesce(sum(m.variation), 0) as quantite "
                    + "from SeuilStock s join s.article a "
                    + "left join MouvementStock m on m.article = a "
                    + "where a.actif = true "
                    + "group by a.id, a.reference, a.designation, a.unite, s.seuilMinimum "
                    + "having coalesce(sum(m.variation), 0) <= s.seuilMinimum "
                    + "order by a.reference asc, a.id asc",
            countQuery = "select count(s) from SeuilStock s join s.article a "
                    + "where a.actif = true and "
                    + "(select coalesce(sum(m.variation), 0) "
                    + "from MouvementStock m where m.article = a) <= s.seuilMinimum")
    Page<ArticleSousSeuil> trouverAlertes(Pageable page);
}