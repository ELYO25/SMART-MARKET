package Smart.Market.vente;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RapportVentesRepository extends Repository<Vente, UUID> {

    interface Totaux {
        long getNombre();

        BigDecimal getMontant();
    }

    @Query("select count(v) as nombre, sum(v.total) as montant "
            + "from Vente v "
            + "where v.creeLe >= :debut and v.creeLe < :fin")
    Totaux totalVentes(
            @Param("debut") Instant debut,
            @Param("fin") Instant fin);

    @Query("select count(r) as nombre, sum(r.montantARembourser) as montant "
            + "from RetourVente r "
            + "where r.creeLe >= :debut and r.creeLe < :fin")
    Totaux totalAnnulations(
            @Param("debut") Instant debut,
            @Param("fin") Instant fin);

    @Query(
            value = "select new Smart.Market.vente.EtatVente("
                    + "v.id, v.reference, v.creePar, v.creeLe, v.total, "
                    + "case when r.id is null then false else true end, "
                    + "r.creeLe, r.auteur) "
                    + "from Vente v "
                    + "left join RetourVente r on r.venteId = v.id "
                    + "where v.creeLe >= :debut and v.creeLe < :fin "
                    + "order by v.creeLe desc, v.id desc",
            countQuery = "select count(v) from Vente v "
                    + "where v.creeLe >= :debut and v.creeLe < :fin")
    Page<EtatVente> etats(
            @Param("debut") Instant debut,
            @Param("fin") Instant fin,
            Pageable page);

    @Query("select new Smart.Market.vente.EtatVente("
            + "v.id, v.reference, v.creePar, v.creeLe, v.total, "
            + "case when r.id is null then false else true end, "
            + "r.creeLe, r.auteur) "
            + "from Vente v "
            + "left join RetourVente r on r.venteId = v.id "
            + "where v.id = :id")
    Optional<EtatVente> etat(@Param("id") UUID id);
}