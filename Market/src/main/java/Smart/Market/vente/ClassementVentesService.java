package Smart.Market.vente;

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
public class ClassementVentesService {

    private static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");

    private final ClassementVentesRepository rapports;

    public ClassementVentesService(ClassementVentesRepository rapports) {
        this.rapports = rapports;
    }

    @Transactional(readOnly = true)
    public ClassementVentes lister(LocalDate du, LocalDate au, int limite) {
        if (du == null || au == null || au.isBefore(du)
                || ChronoUnit.DAYS.between(du, au) > 365
                || du.getYear() < 1900 || au.getYear() > 9998) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Période invalide : indique jusqu'à 366 jours entre 1900 et 9998.");
        }

        if (limite < 1 || limite > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La limite doit être comprise entre 1 et 100.");
        }

        var resultat = rapports.classement(
                du.atStartOfDay(FUSEAU).toInstant(),
                au.plusDays(1).atStartOfDay(FUSEAU).toInstant(),
                PageRequest.of(0, limite));

        List<ClassementArticle> articles = resultat.stream()
                .map(ligne -> new ClassementArticle(
                        ligne.getArticleId(),
                        ligne.getReference(),
                        ligne.getDesignation(),
                        ligne.getUnite(),
                        ligne.getQuantite(),
                        ligne.getChiffreAffaires()))
                .toList();

        return new ClassementVentes(du, au, FUSEAU.getId(), limite, articles);
    }
}