package Smart.Market.stock;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface StockRepository extends Repository<MouvementStock, UUID> {

    Optional<MouvementStock> findByCleOperation(UUID cleOperation);

    MouvementStock save(MouvementStock mouvement);

    Page<MouvementStock> findByArticle_IdOrderByCreeLeDesc(
            UUID articleId,
            Pageable pageable);

    boolean existsByArticle_IdAndLotIsNullAndType(
            UUID articleId,
            MouvementStock.Type type);

    boolean existsByArticle_IdAndLot_IdAndType(
            UUID articleId,
            UUID lotId,
            MouvementStock.Type type);

    @Query("select coalesce(sum(m.variation), 0) from MouvementStock m "
            + "where m.article.id = :articleId")
    BigDecimal soldeArticle(@Param("articleId") UUID articleId);

    @Query("select coalesce(sum(m.variation), 0) from MouvementStock m "
            + "where m.article.id = :articleId and m.lot is null")
    BigDecimal soldeSansLot(@Param("articleId") UUID articleId);

    @Query("select coalesce(sum(m.variation), 0) from MouvementStock m "
            + "where m.lot.id = :lotId")
    BigDecimal soldeLot(@Param("lotId") UUID lotId);
}