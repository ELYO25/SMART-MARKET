package Smart.Market.gestion;

import jakarta.persistence.LockModeType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface DepenseRepository extends Repository<Depense, UUID> {

    interface Totaux {
        long getNombre();

        BigDecimal getMontant();
    }

    Optional<Depense> findById(UUID id);

    Optional<Depense> findByCleOperation(UUID cleOperation);

    Depense save(Depense depense);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Depense d where d.id = :id")
    Optional<Depense> verrouillerParId(@Param("id") UUID id);

    @Query("select d from Depense d "
            + "where d.dateDepense between :du and :au "
            + "order by d.dateDepense desc, d.creeLe desc, d.id desc")
    Page<Depense> lister(
            @Param("du") LocalDate du,
            @Param("au") LocalDate au,
            Pageable page);

    @Query("select count(d) as nombre, sum(d.montant) as montant "
            + "from Depense d "
            + "where d.dateDepense between :du and :au "
            + "and d.annuleeLe is null")
    Totaux totalActif(
            @Param("du") LocalDate du,
            @Param("au") LocalDate au);
}