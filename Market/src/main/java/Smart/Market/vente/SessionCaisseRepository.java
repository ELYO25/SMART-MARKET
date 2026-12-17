package Smart.Market.vente;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface SessionCaisseRepository extends Repository<SessionCaisse, UUID> {

    Optional<SessionCaisse> findById(UUID id);

    Optional<SessionCaisse> findByCleOuverture(UUID cle);

    Optional<SessionCaisse> findByCaisseOuverte(String caisse);

    SessionCaisse save(SessionCaisse session);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SessionCaisse s where s.id = :id")
    Optional<SessionCaisse> verrouiller(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SessionCaisse s where s.caisseOuverte = :caisse")
    Optional<SessionCaisse> verrouillerOuverte(@Param("caisse") String caisse);
}