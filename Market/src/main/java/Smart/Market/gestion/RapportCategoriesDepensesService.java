package Smart.Market.gestion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RapportCategoriesDepensesService {

    private final RapportCategoriesDepensesRepository rapports;

    public RapportCategoriesDepensesService(RapportCategoriesDepensesRepository rapports) {
        this.rapports = rapports;
    }

    @Transactional(readOnly = true)
    public RapportCategoriesDepenses obtenir(LocalDate du, LocalDate au) {
        if (du == null || au == null || au.isBefore(du)
                || du.getYear() < 1900 || au.getYear() > 9998
                || ChronoUnit.DAYS.between(du, au) > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Période invalide : indique jusqu'à 366 jours entre 1900 et 9998.");
        }

        List<LigneCategorieDepense> lignes = rapports.parCategorie(du, au).stream()
                .map(ligne -> new LigneCategorieDepense(
                        ligne.getCategorie(),
                        ligne.getNombre(),
                        ligne.getMontant()))
                .toList();

        long nombre = lignes.stream()
                .mapToLong(LigneCategorieDepense::nombre)
                .sum();

        BigDecimal montant = lignes.stream()
                .map(LigneCategorieDepense::montant)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);

        return new RapportCategoriesDepenses(du, au, lignes, nombre, montant);
    }
}