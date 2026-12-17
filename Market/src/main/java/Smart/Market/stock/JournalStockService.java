package Smart.Market.stock;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class JournalStockService {

    private static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");

    private final JournalStockRepository journal;

    public JournalStockService(JournalStockRepository journal) {
        this.journal = journal;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageJournalStock lister(
            LocalDate du,
            LocalDate au,
            UUID articleId,
            MouvementStock.Type type,
            int page,
            int taille) {

        if (du == null || au == null || au.isBefore(du)
                || du.getYear() < 1900 || au.getYear() > 9998
                || ChronoUnit.DAYS.between(du, au) > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Période invalide : indique jusqu'à 366 jours entre 1900 et 9998.");
        }

        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        Page<MouvementStock> resultat = journal.chercher(
                du.atStartOfDay(FUSEAU).toInstant(),
                au.plusDays(1).atStartOfDay(FUSEAU).toInstant(),
                articleId,
                type,
                page,
                taille);

        List<LigneJournalStock> lignes = resultat.getContent().stream()
                .map(mouvement -> {
                    var article = mouvement.getArticle();
                    var lot = mouvement.getLot();

                    return new LigneJournalStock(
                            mouvement.getId(),
                            mouvement.getCleOperation(),
                            article.getId(),
                            article.getReference(),
                            article.getDesignation(),
                            lot == null ? null : lot.getId(),
                            lot == null ? null : lot.getNumero(),
                            mouvement.getType(),
                            mouvement.getVariation(),
                            mouvement.getMotif(),
                            mouvement.getAuteur(),
                            mouvement.getCreeLe());
                })
                .toList();

        return new PageJournalStock(
                du,
                au,
                FUSEAU.getId(),
                lignes,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }
}