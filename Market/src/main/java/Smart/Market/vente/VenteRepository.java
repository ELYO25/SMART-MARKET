package Smart.Market.vente;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface VenteRepository extends Repository<Vente, UUID> {

    boolean existsByCleOperation(UUID cleOperation);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vente v where v.id = :id")
    Optional<Vente> verrouillerParId(@Param("id") UUID id);
}