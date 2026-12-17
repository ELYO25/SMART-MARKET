package Smart.Market.achat;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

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

    private FactureDto verifierRepetition(
            Facture facture,
            DemandeFacture demande,
            String numero,
            BigDecimal montant,
            String auteur) {
        if (!facture.commande.getId().equals(demande.commandeId())
                || !facture.numero.equals(numero)
                || !facture.dateFacture.equals(demande.dateFacture())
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
                facture.creePar);
    }

    private ResponseStatusException erreur(HttpStatus statut, String message) {
        return new ResponseStatusException(statut, message);
    }
}