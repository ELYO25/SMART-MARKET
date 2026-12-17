package Smart.Market.gestion;

import Smart.Market.stock.MouvementStock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RapportPertesStockService {

    private static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");

    private final RapportPertesStockRepository rapports;

    public RapportPertesStockService(RapportPertesStockRepository rapports) {
        this.rapports = rapports;
    }

    @Transactional(readOnly = true)
    public RapportPertesStock obtenir(LocalDate du, LocalDate au, int limite) {
        if (du == null || au == null || au.isBefore(du)
                || du.getYear() < 1900 || au.getYear() > 9998
                || ChronoUnit.DAYS.between(du, au) > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Période invalide : indique jusqu'à 366 jours entre 1900 et 9998.");
        }

        if (limite < 1 || limite > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La limite doit être comprise entre 1 et 100.");
        }

        var resultat = rapports.pertes(
                du.atStartOfDay(FUSEAU).toInstant(),
                au.plusDays(1).atStartOfDay(FUSEAU).toInstant(),
                List.of(
                        MouvementStock.Type.PERTE,
                        MouvementStock.Type.CASSE,
                        MouvementStock.Type.PEREMPTION),
                PageRequest.of(0, limite));

        List<LignePerteStock> lignes = resultat.stream()
                .map(perte -> new LignePerteStock(
                        perte.getArticleId(),
                        perte.getReference(),
                        perte.getDesignation(),
                        perte.getUnite(),
                        perte.getType(),
                        perte.getNombre(),
                        perte.getQuantite(),
                        perte.getCoutAchat(),
                        perte.getQuantite().multiply(perte.getCoutAchat())))
                .toList();

        return new RapportPertesStock(du, au, FUSEAU.getId(), limite, lignes);
    }
}