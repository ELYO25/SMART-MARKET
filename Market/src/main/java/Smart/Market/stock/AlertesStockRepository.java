package Smart.Market.stock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AlertesStockRepository extends Repository<Lot, UUID> {

    interface LotSolde {
        UUID getLotId();

        String getNumero();

        LocalDate getDateLimite();

        UUID getArticleId();

        String getReference();

        String getDesignation();

        String getUnite();

        boolean getArticleActif();

        BigDecimal getQuantite();
    }

    @Query(
            value = "select l.id as lotId, "
                    + "l.numero as numero, "
                    + "l.dateLimite as dateLimite, "
                    + "a.id as articleId, "
                    + "a.reference as reference, "
                    + "a.designation as designation, "
                    + "a.unite as unite, "
                    + "a.actif as articleActif, "
                    + "sum(m.variation) as quantite "
                    + "from Lot l "
                    + "join l.article a "
                    + "join MouvementStock m on m.lot = l "
                    + "where l.dateLimite <= :limite "
                    + "group by l.id, l.numero, l.dateLimite, "
                    + "a.id, a.reference, a.designation, a.unite, a.actif "
                    + "having sum(m.variation) > 0 "
                    + "order by l.dateLimite asc, l.id asc",
            countQuery = "select count(l) from Lot l "
                    + "where l.dateLimite <= :limite "
                    + "and (select coalesce(sum(m.variation), 0) "
                    + "from MouvementStock m where m.lot = l) > 0")
    Page<LotSolde> lotsAlerte(
            @Param("limite") LocalDate limite,
            Pageable page);
}