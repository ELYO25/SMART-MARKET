package Smart.Market.stock;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AlertesStockService {

    private final AlertesStockRepository alertes;

    public AlertesStockService(AlertesStockRepository alertes) {
        this.alertes = alertes;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageAlertesStock lots(int jours, int page, int taille) {
        if (jours < 0 || jours > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le délai doit être entre 0 et 365 jours.");
        }

        if (page < 0
                || taille < 1
                || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pagination invalide.");
        }

        LocalDate aujourdHui = LocalDate.now();
        LocalDate limite = aujourdHui.plusDays(jours);

        Page<AlertesStockRepository.LotSolde> resultat = alertes.lotsAlerte(
                limite,
                PageRequest.of(page, taille));

        var lignes = resultat.getContent().stream()
                .map(lot -> {
                    long restant = ChronoUnit.DAYS.between(
                            aujourdHui,
                            lot.getDateLimite());

                    return new AlerteLot(
                            lot.getLotId(),
                            lot.getNumero(),
                            lot.getDateLimite(),
                            restant,
                            restant < 0 ? "PERIME" : "PROCHE",
                            lot.getArticleId(),
                            lot.getReference(),
                            lot.getDesignation(),
                            lot.getUnite(),
                            lot.getArticleActif(),
                            lot.getQuantite());
                })
                .toList();

        return new PageAlertesStock(
                aujourdHui,
                limite,
                jours,
                lignes,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }
}