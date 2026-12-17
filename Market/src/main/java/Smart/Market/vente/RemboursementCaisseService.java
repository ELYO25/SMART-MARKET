package Smart.Market.vente;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RemboursementCaisseService {

    private final VenteRepository ventes;
    private final RetourVenteRepository retours;
    private final SessionCaisseRepository sessions;
    private final RemboursementCaisseRepository remboursements;
    private final JournalAuditRepository audit;
    private final EntityManager em;

    public RemboursementCaisseService(
            VenteRepository ventes,
            RetourVenteRepository retours,
            SessionCaisseRepository sessions,
            RemboursementCaisseRepository remboursements,
            JournalAuditRepository audit,
            EntityManager em) {
        this.ventes = ventes;
        this.retours = retours;
        this.sessions = sessions;
        this.remboursements = remboursements;
        this.audit = audit;
        this.em = em;
    }

    public record Demande(UUID cleOperation) {}

    public record Dto(
            UUID id,
            UUID venteId,
            UUID sessionId,
            BigDecimal montant,
            String auteur,
            Instant creeLe) {}

    @Transactional
    public Dto enregistrer(UUID venteId, Demande demande, String auteur) {
        if (venteId == null
                || demande == null
                || demande.cleOperation() == null
                || auteur == null
                || auteur.isBlank()
                || auteur.trim().length() > 150) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Vente, clé et auteur obligatoires.");
        }

        String acteur = auteur.trim();

        ventes.verrouillerParId(venteId)
                .orElseThrow(() ->
                        erreur(HttpStatus.NOT_FOUND, "Vente introuvable."));

        var precedent =
                remboursements.findByCleOperation(demande.cleOperation());

        if (precedent.isPresent()) {
            RemboursementCaisse r = precedent.get();

            if (!r.venteId.equals(venteId) || !r.auteur.equals(acteur)) {
                throw erreur(HttpStatus.CONFLICT, "Clé déjà utilisée.");
            }

            return dto(r);
        }

        if (remboursements.findByVenteId(venteId).isPresent()) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "Cette vente est déjà remboursée.");
        }

        RetourVente retour = retours.findByVenteId(venteId)
                .orElseThrow(() -> erreur(
                        HttpStatus.CONFLICT,
                        "Annule la vente avant le remboursement."));

        if (retour.montantARembourser.signum() <= 0) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "Aucun montant à rembourser.");
        }

        SessionCaisse session = sessions.verrouillerOuverte("PRINCIPALE")
                .orElseThrow(() -> erreur(
                        HttpStatus.CONFLICT,
                        "Ouvre une caisse avant le remboursement."));

        RemboursementCaisse remboursement = remboursements.save(
                new RemboursementCaisse(
                        demande.cleOperation(),
                        venteId,
                        session,
                        retour.montantARembourser,
                        acteur));

        em.flush();

        audit.save(new JournalAudit(
                acteur,
                "REMBOURSEMENT_ESPECES",
                "Vente",
                venteId.toString(),
                "Caisse " + session.id
                        + " ; montant " + remboursement.montant.toPlainString()));

        return dto(remboursement);
    }

    @Transactional(readOnly = true)
    public Dto obtenir(UUID venteId) {
        return remboursements.findByVenteId(venteId)
                .map(this::dto)
                .orElseThrow(() -> erreur(
                        HttpStatus.NOT_FOUND,
                        "Remboursement introuvable."));
    }

    private Dto dto(RemboursementCaisse r) {
        return new Dto(
                r.id,
                r.venteId,
                r.session.getId(),
                r.montant,
                r.auteur,
                r.creeLe);
    }

    private ResponseStatusException erreur(
            HttpStatus statut, String message) {
        return new ResponseStatusException(statut, message);
    }
}