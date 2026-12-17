package Smart.Market.gestion;

import Smart.Market.stock.MouvementStock;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RapportPertesStockRepository
        extends Repository<MouvementStock, UUID> {

    interface TotalPerte {
        UUID getArticleId();
        String getReference();
        String getDesignation();
        String getUnite();
        BigDecimal getCoutAchat();
        MouvementStock.Type getType();
        long getNombre();
        BigDecimal getQuantite();
    }

    @Query("select a.id as articleId, a.reference as reference, "
            + "a.designation as designation, a.unite as unite, "
            + "a.coutAchat as coutAchat, m.type as type, "
            + "count(m) as nombre, sum(-m.variation) as quantite "
            + "from MouvementStock m join m.article a "
            + "where m.creeLe >= :debut and m.creeLe < :fin "
            + "and m.type in :types and m.variation < 0 "
            + "group by a.id, a.reference, a.designation, a.unite, a.coutAchat, m.type "
            + "order by sum(m.variation * a.coutAchat) asc, a.id asc, m.type asc")
    List<TotalPerte> pertes(
            @Param("debut") Instant debut,
            @Param("fin") Instant fin,
            @Param("types") List<MouvementStock.Type> types,
            Pageable page);
}