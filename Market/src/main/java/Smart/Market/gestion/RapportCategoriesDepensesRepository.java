package Smart.Market.gestion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RapportCategoriesDepensesRepository extends Repository<Depense, UUID> {

    interface TotalCategorie {
        CategorieDepense getCategorie();
        long getNombre();
        BigDecimal getMontant();
    }

    @Query("select d.categorie as categorie, count(d) as nombre, "
            + "sum(d.montant) as montant "
            + "from Depense d "
            + "where d.dateDepense between :du and :au "
            + "and d.annuleeLe is null "
            + "group by d.categorie "
            + "order by sum(d.montant) desc, d.categorie asc")
    List<TotalCategorie> parCategorie(
            @Param("du") LocalDate du,
            @Param("au") LocalDate au);
}