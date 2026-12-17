package Smart.Market.gestion;

import Smart.Market.commun.JournalAudit;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ConsultationAuditService {

    private static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");

    private final ConsultationAuditRepository journal;

    public ConsultationAuditService(ConsultationAuditRepository journal) {
        this.journal = journal;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageAudit lister(
            LocalDate du,
            LocalDate au,
            String acteur,
            String action,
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

        String acteurValide = filtre(acteur, 150);
        String actionValide = filtre(action, 100);

        Page<JournalAudit> resultat = journal.chercher(
                du.atStartOfDay(FUSEAU).toInstant(),
                au.plusDays(1).atStartOfDay(FUSEAU).toInstant(),
                acteurValide,
                actionValide,
                page,
                taille);

        List<LigneAudit> lignes = resultat.getContent().stream()
                .map(entree -> new LigneAudit(
                        entree.getId(),
                        entree.getCreeLe(),
                        entree.getActeur(),
                        entree.getAction(),
                        entree.getTypeEntite(),
                        entree.getIdentifiantEntite(),
                        entree.getDetails()))
                .toList();

        return new PageAudit(
                du,
                au,
                FUSEAU.getId(),
                lignes,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    private String filtre(String valeur, int maximum) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        String resultat = valeur.trim();
        if (resultat.length() > maximum) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtre trop long.");
        }
        return resultat;
    }
}