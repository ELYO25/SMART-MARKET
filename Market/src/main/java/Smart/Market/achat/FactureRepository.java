package Smart.Market.achat;

import java.util.Optional;
import java.util.UUID;
import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface FactureRepository extends Repository<Facture, UUID> {

    Optional<Facture> findById(UUID id);

    Optional<Facture> findByCleOperation(UUID cleOperation);

    Optional<Facture> findByFournisseur_IdAndNumeroNormalise(
            UUID fournisseurId,
            String numeroNormalise);

    Page<Facture> findAllByOrderByCreeLeDescIdDesc(Pageable page);

    Page<Facture> findByDateEcheanceLessThanEqualOrderByDateEcheanceAscIdAsc(
            LocalDate date, Pageable page);

    Facture save(Facture facture);
}