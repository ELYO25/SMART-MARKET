package Smart.Market.gestion;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GestionService {

    private final DepenseRepository depenses;
    private final JournalAuditRepository audit;
    private final EntityManager em;

    public GestionService(
            DepenseRepository depenses,
            JournalAuditRepository audit,
            EntityManager em) {
        this.depenses = depenses;
        this.audit = audit;
        this.em = em;
    }

    public record Creation(
            UUID cleOperation,
            CategorieDepense categorie,
            String description,
            BigDecimal montant,
            LocalDate dateDepense) {
    }

    public record Annulation(Long version, String motif) {
    }

    public record DepenseDto(
            UUID id,
            long version,
            UUID cleOperation,
            CategorieDepense categorie,
            String description,
            BigDecimal montant,
            LocalDate dateDepense,
            String creePar,
            Instant creeLe,
            boolean annulee,
            String annuleePar,
            Instant annuleeLe,
            String motifAnnulation) {
    }

    public record PageDepenses(
            List<DepenseDto> depenses,
            int page,
            int taille,
            long total) {
    }

    public record BilanDepenses(
            LocalDate du,
            LocalDate au,
            long nombre,
            BigDecimal montant) {
    }

    public List<CategorieDepense> categories() {
        return Arrays.asList(CategorieDepense.values());
    }

    @Transactional
    public DepenseDto creer(Creation demande, String auteur) {
        if (demande == null
                || demande.cleOperation() == null
                || demande.categorie() == null
                || demande.dateDepense() == null) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "La clé, la catégorie et la date sont obligatoires.");
        }

        verifierDates(demande.dateDepense(), demande.dateDepense());

        String description = texte(demande.description(), "La description", 500);
        String auteurValide = texte(auteur, "L'auteur", 150);
        BigDecimal montant = montant(demande.montant());

        em.createNativeQuery(
                        "select 1 from pg_advisory_xact_lock(hashtextextended(:cle, 17583))")
                .setParameter("cle", demande.cleOperation().toString())
                .getSingleResult();

        var precedente = depenses.findByCleOperation(demande.cleOperation());

        if (precedente.isPresent()) {
            Depense existante = precedente.get();

            if (existante.categorie != demande.categorie()
                    || !existante.description.equals(description)
                    || existante.montant.compareTo(montant) != 0
                    || !existante.dateDepense.equals(demande.dateDepense())
                    || !existante.creePar.equals(auteurValide)) {
                throw erreur(
                        HttpStatus.CONFLICT,
                        "Cette clé correspond déjà à une autre dépense.");
            }

            return dto(existante);
        }

        Depense depense = depenses.save(new Depense(
                demande.cleOperation(),
                demande.categorie(),
                description,
                montant,
                demande.dateDepense(),
                auteurValide));

        em.flush();
        audit(auteurValide, "CREATION_DEPENSE", depense, description);

        return dto(depense);
    }

    @Transactional
    public DepenseDto annuler(UUID id, Annulation demande, String auteur) {
        if (demande == null) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Le motif et la version sont obligatoires.");
        }

        String motif = texte(demande.motif(), "Le motif", 500);
        String auteurValide = texte(auteur, "L'auteur", 150);

        Depense depense = depenses.verrouillerParId(id)
                .orElseThrow(() -> erreur(
                        HttpStatus.NOT_FOUND,
                        "Dépense introuvable."));

        if (depense.annuleeLe != null) {
            if (!depense.motifAnnulation.equals(motif)
                    || !depense.annuleePar.equals(auteurValide)) {
                throw erreur(
                        HttpStatus.CONFLICT,
                        "Cette dépense est déjà annulée.");
            }

            return dto(depense);
        }

        if (demande.version() == null
                || demande.version().longValue() != depense.version) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "La dépense a changé. Recharge-la.");
        }

        depense.annuleeLe = Instant.now();
        depense.annuleePar = auteurValide;
        depense.motifAnnulation = motif;

        em.flush();
        audit(auteurValide, "ANNULATION_DEPENSE", depense, motif);

        return dto(depense);
    }

    @Transactional(readOnly = true)
    public DepenseDto obtenir(UUID id) {
        return depenses.findById(id)
                .map(this::dto)
                .orElseThrow(() -> erreur(
                        HttpStatus.NOT_FOUND,
                        "Dépense introuvable."));
    }

    @Transactional(readOnly = true)
    public PageDepenses lister(
            LocalDate du,
            LocalDate au,
            int page,
            int taille) {
        verifierDates(du, au);

        if (page < 0
                || taille < 1
                || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw erreur(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        Page<Depense> resultat = depenses.lister(
                du,
                au,
                PageRequest.of(page, taille));

        return new PageDepenses(
                resultat.getContent().stream().map(this::dto).toList(),
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    @Transactional(readOnly = true)
    public BilanDepenses bilan(LocalDate du, LocalDate au) {
        verifierDates(du, au);

        var total = depenses.totalActif(du, au);

        BigDecimal somme = total.getMontant() == null
                ? BigDecimal.ZERO.setScale(2)
                : total.getMontant();

        return new BilanDepenses(du, au, total.getNombre(), somme);
    }

    private DepenseDto dto(Depense depense) {
        return new DepenseDto(
                depense.id,
                depense.version,
                depense.cleOperation,
                depense.categorie,
                depense.description,
                depense.montant,
                depense.dateDepense,
                depense.creePar,
                depense.creeLe,
                depense.annuleeLe != null,
                depense.annuleePar,
                depense.annuleeLe,
                depense.motifAnnulation);
    }

    private void audit(
            String auteur,
            String action,
            Depense depense,
            String details) {
        audit.save(new JournalAudit(
                auteur,
                action,
                "Depense",
                depense.id.toString(),
                details));
    }

    private BigDecimal montant(BigDecimal valeur) {
        if (valeur == null || valeur.signum() <= 0) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Le montant doit être supérieur à zéro.");
        }

        try {
            BigDecimal resultat = valeur.setScale(
                    2,
                    RoundingMode.UNNECESSARY);

            if (resultat.precision() > 19) {
                throw erreur(HttpStatus.BAD_REQUEST, "Le montant est trop élevé.");
            }

            return resultat;
        } catch (ArithmeticException exception) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Le montant ne doit pas dépasser deux décimales.");
        }
    }

    private void verifierDates(LocalDate du, LocalDate au) {
        if (du == null
                || au == null
                || au.isBefore(du)
                || du.getYear() < 1900
                || au.getYear() > 9998
                || ChronoUnit.DAYS.between(du, au) > 365) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Période invalide : indique jusqu'à 366 jours "
                            + "entre les années 1900 et 9998.");
        }
    }

    private String texte(String valeur, String nom, int maximum) {
        if (valeur == null
                || valeur.isBlank()
                || valeur.trim().length() > maximum) {
            throw erreur(HttpStatus.BAD_REQUEST, nom + " est invalide.");
        }

        return valeur.trim();
    }

    private ResponseStatusException erreur(HttpStatus statut, String detail) {
        return new ResponseStatusException(statut, detail);
    }
}