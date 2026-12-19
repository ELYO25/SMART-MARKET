package Smart.Market.vente;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ClassementVentesRepository extends Repository<Vente, UUID> {

    interface LigneClassement {
        UUID getArticleId();
        String getReference();
        String getDesignation();
        String getUnite();
        BigDecimal getQuantite();
        BigDecimal getChiffreAffaires();
    }

    @Query("select l.articleId as articleId, "
            + "coalesce(a.reference, max(l.reference)) as reference, "
            + "coalesce(a.designation, max(l.designation)) as designation, "
            + "l.unite as unite, sum(l.quantite) as quantite, "
            + "sum(l.sousTotal - coalesce(l.remiseLigne, 0)) as chiffreAffaires "
            + "from Vente v join v.lignes l "
            + "left join Article a on a.id = l.articleId "
            + "where v.creeLe >= :debut and v.creeLe < :fin "
            + "and not exists (select r.id from RetourVente r where r.venteId = v.id) "
            + "group by l.articleId, l.unite, a.reference, a.designation "
            + "order by sum(l.sousTotal - coalesce(l.remiseLigne, 0)) desc, l.articleId asc, l.unite asc")
    List<LigneClassement> classement(
            @Param("debut") Instant debut,
            @Param("fin") Instant fin,
            Pageable page);
}