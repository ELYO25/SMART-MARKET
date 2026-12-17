package Smart.Market.vente;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.repository.Repository;

public interface RetourVenteRepository extends Repository<RetourVente, UUID> {

    Optional<RetourVente> findByVenteId(UUID venteId);

    RetourVente save(RetourVente retour);
}