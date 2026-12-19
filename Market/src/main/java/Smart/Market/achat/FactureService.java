package Smart.Market.achat;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FactureService {

    private final FactureRepository factures;
    private final CommandeRepository commandes;
    private final JournalAuditRepository audit;
    private final EntityManager em;

    public FactureService(
            FactureRepository factures,
            CommandeRepository commandes,
            JournalAuditRepository audit,
            EntityManager em) {
        this.factures = factures;
        this.commandes = commandes;
        this.audit = audit;
        this.em = em;
    }

    public record PageFactures(
            List<FactureDto> factures,
            int page,
            int taille,
            long total) {
    }

    public record DemandeReglement(UUID cleOperation, BigDecimal montant,
                                   LocalDate dateReglement, String reference) {
    }

    public record ModificationEcheance(LocalDate ancienneDateEcheance, LocalDate dateEcheance) {
    }

    public record ReglementDto(UUID cleOperation, BigDecimal montant, LocalDate dateReglement,
                               String reference, String auteur, Instant enregistreLe) {
    }

    public record ReglementsFacture(UUID factureId, BigDecimal montantFacture,
                                    BigDecimal montantEnregistre, BigDecimal soldeIndicatif,
                                    List<ReglementDto> reglements, String avertissement) {
    }

    @Transactional
    public ReglementsFacture enregistrerReglementExterne(
            UUID factureId, DemandeReglement demande, String auteur) {
        if (factureId == null || demande == null || demande.cleOperation() == null
                || demande.dateReglement() == null || demande.dateReglement().getYear() < 1900
                || demande.dateReglement().getYear() > 9998
                || demande.reference() == null || demande.reference().isBlank()
                || demande.reference().trim().length() > 150
                || auteur == null || auteur.isBlank() || auteur.trim().length() > 150) {
            throw erreur(HttpStatus.BAD_REQUEST, "Données de règlement externe invalides.");
        }
        BigDecimal somme = montant(demande.montant());
        String reference = demande.reference().trim();
        String acteur = auteur.trim();
        em.createNativeQuery("select 1 from pg_advisory_xact_lock(hashtextextended(:cle, 17585))")
                .setParameter("cle", demande.cleOperation().toString()).getSingleResult();
        var existantes = em.createQuery(
                        "select f from Facture f join f.reglements r where r.cleOperation = :cle",
                        Facture.class)
                .setParameter("cle", demande.cleOperation()).setMaxResults(1).getResultList();
        if (!existantes.isEmpty()) {
            Facture facture = existantes.get(0);
            Facture.Reglement precedent = facture.reglements.stream()
                    .filter(r -> r.cleOperation.equals(demande.cleOperation()))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Règlement introuvable."));
            if (!facture.id.equals(factureId) || precedent.montant.compareTo(somme) != 0
                    || !precedent.dateReglement.equals(demande.dateReglement())
                    || !precedent.reference.equals(reference) || !precedent.auteur.equals(acteur)) {
                throw erreur(HttpStatus.CONFLICT, "Cette clé correspond à un autre règlement.");
            }
            return reglementsDto(facture);
        }
        Facture facture = em.find(Facture.class, factureId, LockModeType.PESSIMISTIC_WRITE);
        if (facture == null) {
            throw erreur(HttpStatus.NOT_FOUND, "Facture introuvable.");
        }
        if (demande.dateReglement().isBefore(facture.dateFacture)) {
            throw erreur(HttpStatus.BAD_REQUEST, "Le règlement ne peut pas précéder la facture.");
        }
        BigDecimal deja = facture.reglements.stream().map(r -> r.montant)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (deja.add(somme).compareTo(facture.montant) > 0) {
            throw erreur(HttpStatus.CONFLICT, "Les règlements enregistrés dépasseraient la facture.");
        }
        facture.reglements.add(new Facture.Reglement(demande.cleOperation(), somme,
                demande.dateReglement(), reference, acteur));
        em.flush();
        audit.save(new JournalAudit(acteur, "REGLEMENT_EXTERNE_FOURNISSEUR", "Facture",
                facture.id.toString(), "Montant : " + somme.toPlainString()
                        + " Ar ; référence : " + reference));
        return reglementsDto(facture);
    }

    @Transactional(readOnly = true)
    public ReglementsFacture obtenirReglements(UUID factureId) {
        Facture facture = factures.findById(factureId)
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Facture introuvable."));
        return reglementsDto(facture);
    }

    private ReglementsFacture reglementsDto(Facture facture) {
        List<ReglementDto> lignes = facture.reglements.stream()
                .map(r -> new ReglementDto(r.cleOperation, r.montant, r.dateReglement,
                        r.reference, r.auteur, r.enregistreLe)).toList();
        BigDecimal enregistre = facture.reglements.stream().map(r -> r.montant)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return new ReglementsFacture(facture.id, facture.montant, enregistre,
                facture.montant.subtract(enregistre), lignes,
                "Seuls les règlements externes saisis ici sont comptés ; aucun mouvement de caisse n'est créé.");
    }

    @Transactional
    public FactureDto creer(DemandeFacture demande, String auteur) {
        verifier(demande, auteur);

        String numero = demande.numero().trim();
        String normalise = numero.toLowerCase(Locale.ROOT);
        BigDecimal montant = montant(demande.montant());

        var precedente = factures.findByCleOperation(demande.cleOperation());
        if (precedente.isPresent()) {
            return verifierRepetition(
                    precedente.get(), demande, numero, montant, auteur);
        }

        Commande commande = commandes.verrouillerParId(demande.commandeId())
                .orElseThrow(() -> erreur(
                        HttpStatus.NOT_FOUND, "Commande introuvable."));

        precedente = factures.findByCleOperation(demande.cleOperation());
        if (precedente.isPresent()) {
            return verifierRepetition(
                    precedente.get(), demande, numero, montant, auteur);
        }

        if (commande.getStatut() != Commande.Statut.APPROUVEE) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "La commande doit être approuvée.");
        }

        if (factures.findByFournisseur_IdAndNumeroNormalise(
                commande.getFournisseur().getId(), normalise).isPresent()) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "Ce numéro de facture existe déjà pour ce fournisseur.");
        }

        Facture facture = new Facture(
                demande.cleOperation(),
                commande,
                numero,
                normalise,
                demande.dateFacture(),
                montant,
                auteur);
        facture.dateEcheance = demande.dateEcheance();
        facture.dateEcheanceInitiale = demande.dateEcheance();

        factures.save(facture);
        em.flush();

        audit.save(new JournalAudit(
                auteur,
                "CREATION_FACTURE_FOURNISSEUR",
                "Facture",
                facture.id.toString(),
                "Facture " + facture.numero
                        + " ; commande " + commande.getReference()));

        return dto(facture);
    }

    @Transactional(readOnly = true)
    public FactureDto obtenir(UUID id) {
        return dto(factures.findById(id)
                .orElseThrow(() -> erreur(
                        HttpStatus.NOT_FOUND, "Facture introuvable.")));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageFactures lister(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw erreur(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        Page<Facture> resultat = factures.findAllByOrderByCreeLeDescIdDesc(
                PageRequest.of(page, taille));

        return new PageFactures(
                resultat.getContent().stream().map(this::dto).toList(),
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageFactures echeances(LocalDate jusquAu, int page, int taille) {
        if (jusquAu == null || jusquAu.getYear() < 1900 || jusquAu.getYear() > 9998
                || page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw erreur(HttpStatus.BAD_REQUEST, "Date ou pagination invalide.");
        }
        Page<Facture> resultat = factures.findByDateEcheanceLessThanEqualOrderByDateEcheanceAscIdAsc(
                jusquAu, PageRequest.of(page, taille));
        return new PageFactures(resultat.getContent().stream().map(this::dto).toList(),
                resultat.getNumber(), resultat.getSize(), resultat.getTotalElements());
    }

    @Transactional
    public FactureDto modifierEcheance(UUID id, ModificationEcheance demande, String auteur) {
        if (id == null || demande == null || auteur == null || auteur.isBlank()
                || auteur.trim().length() > 150) {
            throw erreur(HttpStatus.BAD_REQUEST, "Données d'échéance invalides.");
        }
        Facture facture = em.find(Facture.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (facture == null) {
            throw erreur(HttpStatus.NOT_FOUND, "Facture introuvable.");
        }
        LocalDate nouvelle = demande.dateEcheance();
        if (nouvelle != null && (nouvelle.getYear() < 1900 || nouvelle.getYear() > 9998
                || nouvelle.isBefore(facture.dateFacture))) {
            throw erreur(HttpStatus.BAD_REQUEST, "La date d'échéance est invalide.");
        }
        if (Objects.equals(facture.dateEcheance, nouvelle)) {
            return dto(facture);
        }
        if (!Objects.equals(facture.dateEcheance, demande.ancienneDateEcheance())) {
            throw erreur(HttpStatus.CONFLICT, "L'échéance a changé. Recharge la facture.");
        }
        LocalDate ancienne = facture.dateEcheance;
        facture.dateEcheance = nouvelle;
        em.flush();
        audit.save(new JournalAudit(auteur.trim(), "MODIFICATION_ECHEANCE_FACTURE",
                "Facture", facture.id.toString(), "Ancienne : " + ancienne + " ; nouvelle : " + nouvelle));
        return dto(facture);
    }

    private FactureDto verifierRepetition(
            Facture facture,
            DemandeFacture demande,
            String numero,
            BigDecimal montant,
            String auteur) {
        if (!facture.commande.getId().equals(demande.commandeId())
                || !facture.numero.equals(numero)
                || !facture.dateFacture.equals(demande.dateFacture())
                || !Objects.equals(facture.dateEcheanceInitiale, demande.dateEcheance())
                || facture.montant.compareTo(montant) != 0
                || !facture.creePar.equals(auteur)) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "Cette clé d'opération correspond à une autre facture.");
        }

        return dto(facture);
    }

    private void verifier(DemandeFacture demande, String auteur) {
        if (demande == null
                || demande.cleOperation() == null
                || demande.commandeId() == null
                || demande.numero() == null
                || demande.numero().isBlank()
                || demande.numero().trim().length() > 150
                || demande.numero().trim().toLowerCase(Locale.ROOT).length() > 150
                || demande.dateFacture() == null
                || demande.dateFacture().getYear() < 1900
                || demande.dateFacture().getYear() > 9998
                || (demande.dateEcheance() != null
                    && (demande.dateEcheance().getYear() < 1900
                        || demande.dateEcheance().getYear() > 9998
                        || demande.dateEcheance().isBefore(demande.dateFacture())))
                || auteur == null
                || auteur.isBlank()
                || auteur.length() > 150) {
            throw erreur(HttpStatus.BAD_REQUEST, "Données de facture invalides.");
        }
    }

    private BigDecimal montant(BigDecimal valeur) {
        if (valeur == null || valeur.signum() <= 0) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Le montant doit être supérieur à zéro.");
        }

        try {
            BigDecimal resultat = valeur.setScale(2, RoundingMode.UNNECESSARY);

            if (resultat.precision() > 19) {
                throw erreur(HttpStatus.BAD_REQUEST, "Montant trop élevé.");
            }

            return resultat;
        } catch (ArithmeticException exception) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Le montant accepte au maximum deux décimales.");
        }
    }

    private FactureDto dto(Facture facture) {
        return new FactureDto(
                facture.id,
                facture.cleOperation,
                facture.commande.getId(),
                facture.commande.getReference(),
                facture.fournisseur.getId(),
                facture.commande.getFournisseurNom(),
                facture.numero,
                facture.dateFacture,
                facture.montant,
                facture.creeLe,
                facture.creePar,
                facture.dateEcheance);
    }

    private ResponseStatusException erreur(HttpStatus statut, String message) {
        return new ResponseStatusException(statut, message);
    }
}