package Smart.Market.gestion;

import Smart.Market.catalogue.Article;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface AlertesPrixRepository extends Repository<Article, UUID> {

    @Query(
            value = "select a from Article a "
                    + "where a.actif = true and a.prixVente < a.coutAchat "
                    + "order by a.reference asc, a.id asc",
            countQuery = "select count(a) from Article a "
                    + "where a.actif = true and a.prixVente < a.coutAchat")
    Page<Article> trouverAlertes(Pageable page);
}