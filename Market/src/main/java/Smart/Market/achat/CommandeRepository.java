package Smart.Market.achat;

import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface CommandeRepository extends Repository<Commande, UUID> {

    Optional<Commande> findById(UUID id);

    Optional<Commande> findByCleOperation(UUID cleOperation);

    Page<Commande> findAllByOrderByCreeLeDesc(Pageable pageable);

    Commande save(Commande commande);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commande c where c.id = :id")
    Optional<Commande> verrouillerParId(@Param("id") UUID id);
}