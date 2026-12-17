package Smart.Market.gestion;

import Smart.Market.stock.SeuilStockService;
import Smart.Market.vente.RapportVentesService;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TableauBordService {

    private final RapportVentesService ventes;
    private final GestionService gestion;
    private final SeuilStockService seuils;
    private final AlertesPrixService prix;

    public TableauBordService(
            RapportVentesService ventes,
            GestionService gestion,
            SeuilStockService seuils,
            AlertesPrixService prix) {
        this.ventes = ventes;
        this.gestion = gestion;
        this.seuils = seuils;
        this.prix = prix;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableauBord obtenir(LocalDate du, LocalDate au) {
        if (du == null || au == null || au.isBefore(du)
                || du.getYear() < 1900 || au.getYear() > 9998
                || ChronoUnit.DAYS.between(du, au) > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Période invalide : indique jusqu'à 366 jours entre 1900 et 9998.");
        }

        var bilanVentes = ventes.bilan(du, au);
        var bilanDepenses = gestion.bilan(du, au);

        VueVentes vueVentes = new VueVentes(
                bilanVentes.nombreVentes(),
                bilanVentes.montantVentes(),
                bilanVentes.nombreAnnulations(),
                bilanVentes.montantAnnulations(),
                bilanVentes.variationTheorique());

        VueDepenses vueDepenses = new VueDepenses(
                bilanDepenses.nombre(),
                bilanDepenses.montant());

        return new TableauBord(
                du,
                au,
                bilanVentes.fuseauHoraire(),
                vueVentes,
                vueDepenses,
                seuils.alertes(0, 1).total(),
                prix.lister(0, 1).total());
    }
}