package Smart.Market.vente;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MouvementCaisseRepository extends Repository<MouvementCaisse, UUID> {
    Optional<MouvementCaisse> findByCleOperation(UUID cle);
    MouvementCaisse save(MouvementCaisse mouvement);

    Page<MouvementCaisse> findBySession_IdOrderByCreeLeDescIdDesc(
            UUID sessionId, Pageable page);

    @Query("select coalesce(sum(m.montant), 0) from MouvementCaisse m "
            + "where m.session.id = :session and m.type = :type")
    BigDecimal total(
            @Param("session") UUID session,
            @Param("type") MouvementCaisse.Type type);
}