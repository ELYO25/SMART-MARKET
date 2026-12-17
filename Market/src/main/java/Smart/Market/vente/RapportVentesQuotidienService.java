package Smart.Market.vente;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RapportVentesQuotidienService {

    private static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");

    private final RapportVentesRepository rapports;

    public RapportVentesQuotidienService(RapportVentesRepository rapports) {
        this.rapports = rapports;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public RapportVentesQuotidien lister(LocalDate du, LocalDate au) {
        verifierDates(du, au);

        List<JourVentes> jours = new ArrayList<>();

        for (LocalDate jour = du; !jour.isAfter(au); jour = jour.plusDays(1)) {
            Instant debut = jour.atStartOfDay(FUSEAU).toInstant();
            Instant fin = jour.plusDays(1).atStartOfDay(FUSEAU).toInstant();

            var ventes = rapports.totalVentes(debut, fin);
            var annulations = rapports.totalAnnulations(debut, fin);

            BigDecimal montantVentes = montant(ventes.getMontant());
            BigDecimal montantAnnulations = montant(annulations.getMontant());

            jours.add(new JourVentes(
                    jour,
                    ventes.getNombre(),
                    montantVentes,
                    annulations.getNombre(),
                    montantAnnulations,
                    montantVentes.subtract(montantAnnulations)));
        }

        return new RapportVentesQuotidien(
                du,
                au,
                FUSEAU.getId(),
                List.copyOf(jours));
    }

    private void verifierDates(LocalDate du, LocalDate au) {
        if (du == null || au == null
                || au.isBefore(du)
                || du.getYear() < 1900
                || au.getYear() > 9998
                || ChronoUnit.DAYS.between(du, au) > 30) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Indique une période valide de 31 jours maximum.");
        }
    }

    private BigDecimal montant(BigDecimal valeur) {
        return valeur == null ? BigDecimal.ZERO.setScale(2) : valeur;
    }
}