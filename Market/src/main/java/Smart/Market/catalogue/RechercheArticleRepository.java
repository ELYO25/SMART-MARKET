package Smart.Market.catalogue;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RechercheArticleRepository extends Repository<Article, UUID> {

    String FILTRE = "from Article a where a.actif = true and ("
            + "lower(a.reference) like lower(:motif) escape '!' "
            + "or lower(a.designation) like lower(:motif) escape '!' "
            + "or exists (select a2.id from Article a2 join a2.codesBarres code "
            + "where a2.id = a.id and lower(code) like lower(:motif) escape '!')) ";

    @Query(
            value = "select a " + FILTRE + "order by a.designation asc, a.id asc",
            countQuery = "select count(a) " + FILTRE)
    Page<Article> rechercher(@Param("motif") String motif, Pageable page);
}