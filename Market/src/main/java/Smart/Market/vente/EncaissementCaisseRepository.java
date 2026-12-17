package Smart.Market.vente;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface EncaissementCaisseRepository
        extends Repository<EncaissementCaisse, UUID> {

    Optional<EncaissementCaisse> findByVenteId(UUID venteId);

    EncaissementCaisse save(EncaissementCaisse encaissement);

    Page<EncaissementCaisse> findBySession_IdOrderByCreeLeDescIdDesc(
            UUID id, Pageable page);

    @Query("select coalesce(sum(e.montant), 0) "
            + "from EncaissementCaisse e where e.session.id = :id")
    BigDecimal total(@Param("id") UUID id);
}