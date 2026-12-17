package Smart.Market.vente;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RapportVentesService {

    private static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");

    private final RapportVentesRepository rapports;

    public RapportVentesService(RapportVentesRepository rapports) {
        this.rapports = rapports;
    }

    public record PageEtats(
            List<EtatVente> ventes,
            int page,
            int taille,
            long total) {
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BilanVentes bilan(LocalDate du, LocalDate au) {
        verifierDates(du, au);

        Instant debut = du.atStartOfDay(FUSEAU).toInstant();
        Instant fin = au.plusDays(1).atStartOfDay(FUSEAU).toInstant();

        var ventes = rapports.totalVentes(debut, fin);
        var annulations = rapports.totalAnnulations(debut, fin);

        BigDecimal montantVentes = montant(ventes.getMontant());
        BigDecimal montantAnnulations = montant(annulations.getMontant());

        return new BilanVentes(
                du,
                au,
                FUSEAU.getId(),
                ventes.getNombre(),
                montantVentes,
                annulations.getNombre(),
                montantAnnulations,
                montantVentes.subtract(montantAnnulations));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageEtats lister(
            LocalDate du,
            LocalDate au,
            int page,
            int taille) {
        verifierDates(du, au);

        if (page < 0
                || taille < 1
                || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pagination invalide.");
        }

        Page<EtatVente> resultat = rapports.etats(
                du.atStartOfDay(FUSEAU).toInstant(),
                au.plusDays(1).atStartOfDay(FUSEAU).toInstant(),
                PageRequest.of(page, taille));

        return new PageEtats(
                resultat.getContent(),
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    @Transactional(readOnly = true)
    public EtatVente obtenir(UUID id) {
        return rapports.etat(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vente introuvable."));
    }

    private void verifierDates(LocalDate du, LocalDate au) {
        if (du == null
                || au == null
                || au.isBefore(du)
                || ChronoUnit.DAYS.between(du, au) > 365
                || du.getYear() < 1900
                || au.getYear() > 9998) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Période invalide : indique jusqu'à 366 jours "
                            + "entre les années 1900 et 9998.");
        }
    }

    private BigDecimal montant(BigDecimal valeur) {
        return valeur == null ? BigDecimal.ZERO.setScale(2) : valeur;
    }
}