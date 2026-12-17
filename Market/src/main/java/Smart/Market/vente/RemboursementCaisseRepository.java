package Smart.Market.vente;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RemboursementCaisseRepository
        extends Repository<RemboursementCaisse, UUID> {

    Optional<RemboursementCaisse> findByCleOperation(UUID cleOperation);

    Optional<RemboursementCaisse> findByVenteId(UUID venteId);

    RemboursementCaisse save(RemboursementCaisse remboursement);

    @Query("select coalesce(sum(r.montant), 0) "
            + "from RemboursementCaisse r where r.session.id = :id")
    BigDecimal total(@Param("id") UUID id);
}