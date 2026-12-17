package Smart.Market.synchronisation;

import Smart.Market.gestion.GestionService;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class SynchronisationService {
    private final OperationSynchroniseeRepository operations;
    private final GestionService gestion;
    private final EntityManager em;

    public SynchronisationService(OperationSynchroniseeRepository operations,
                                  GestionService gestion, EntityManager em) {
        this.operations = operations;
        this.gestion = gestion;
        this.em = em;
    }

    public record DemandeDepense(UUID appareilId, Instant dateClient,
                                 Long versionBase,
                                 GestionService.Creation depense) {
    }

    public record Resultat(UUID cleOperation, UUID depenseId,
                           String statut, long version,
                           Instant appliqueLe, boolean dejaSynchronisee) {
    }

    @Transactional
    public Resultat synchroniserDepense(DemandeDepense demande, String auteur) {
        if (demande == null || demande.appareilId() == null
                || demande.dateClient() == null || demande.versionBase() == null
                || demande.depense() == null || demande.depense().cleOperation() == null
                || demande.depense().categorie() == null
                || demande.depense().description() == null
                || demande.depense().montant() == null
                || demande.depense().dateDepense() == null
                || auteur == null || auteur.isBlank() || auteur.trim().length() > 150) {
            throw erreur(HttpStatus.BAD_REQUEST, "Données de synchronisation incomplètes.");
        }
        if (demande.versionBase() != 0L) {
            throw erreur(HttpStatus.CONFLICT, "Seule la création en version 0 est acceptée.");
        }

        GestionService.Creation depense = demande.depense();
        Instant dateClient = demande.dateClient().truncatedTo(ChronoUnit.MICROS);
        String auteurValide = auteur.trim();

        em.createNativeQuery(
                        "select 1 from pg_advisory_xact_lock(hashtextextended(:cle, 17583))")
                .setParameter("cle", depense.cleOperation().toString())
                .getSingleResult();

        var precedente = operations.findById(depense.cleOperation());
        if (precedente.isPresent()) {
            OperationSynchronisee operation = precedente.get();
            if (!operation.appareilId.equals(demande.appareilId())
                    || !operation.dateClient.equals(dateClient)
                    || !operation.auteur.equals(auteurValide)
                    || operation.categorie != depense.categorie()
                    || !operation.description.equals(depense.description().trim())
                    || operation.montant.compareTo(depense.montant()) != 0
                    || !operation.dateDepense.equals(depense.dateDepense())) {
                throw erreur(HttpStatus.CONFLICT,
                        "Cette clé correspond à une autre opération.");
            }
            return resultat(operation, true);
        }

        GestionService.DepenseDto creee = gestion.creer(depense, auteurValide);
        OperationSynchronisee operation =
                new OperationSynchronisee(demande.appareilId(), dateClient, creee);
        em.persist(operation);
        em.flush();
        return resultat(operation, false);
    }

    @Transactional(readOnly = true)
    public Resultat obtenir(UUID cleOperation, String auteur) {
        OperationSynchronisee operation = operations.findById(cleOperation)
                .filter(o -> o.auteur.equals(auteur))
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Opération introuvable."));
        return resultat(operation, true);
    }

    private Resultat resultat(OperationSynchronisee operation, boolean dejaSynchronisee) {
        return new Resultat(operation.cleOperation, operation.depenseId, "APPLIQUEE",
                operation.version, operation.appliqueLe, dejaSynchronisee);
    }

    private ResponseStatusException erreur(HttpStatus statut, String message) {
        return new ResponseStatusException(statut, message);
    }
}