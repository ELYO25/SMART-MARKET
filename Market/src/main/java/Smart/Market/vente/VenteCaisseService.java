package Smart.Market.vente;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VenteCaisseService {

    private final VenteService ventes;
    private final VenteRepository venteRepository;
    private final SessionCaisseRepository sessions;
    private final EncaissementCaisseRepository encaissements;
    private final JournalAuditRepository audit;

    public VenteCaisseService(
            VenteService ventes,
            VenteRepository venteRepository,
            SessionCaisseRepository sessions,
            EncaissementCaisseRepository encaissements,
            JournalAuditRepository audit) {
        this.ventes = ventes;
        this.venteRepository = venteRepository;
        this.sessions = sessions;
        this.encaissements = encaissements;
        this.audit = audit;
    }

    @Transactional
    public VenteService.VenteDto creer(
            VenteService.Demande demande,
            String auteur) {

        boolean dejaExistante = demande != null
                && demande.cleOperation() != null
                && venteRepository.existsByCleOperation(demande.cleOperation());

        VenteService.VenteDto vente = ventes.creer(demande, auteur);

        if (dejaExistante || encaissements.findByVenteId(vente.id()).isPresent()) {
            return vente;
        }

        SessionCaisse session = sessions.verrouillerOuverte("PRINCIPALE")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Ouvre une caisse avant de valider la vente."));

        if (session.fermeLe != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La caisse est fermée.");
        }

        if (encaissements.findByVenteId(vente.id()).isPresent()) {
            return vente;
        }

        encaissements.save(new EncaissementCaisse(session, vente, auteur));

        audit.save(new JournalAudit(
                auteur,
                "ENCAISSEMENT_VENTE",
                "SessionCaisse",
                session.id.toString(),
                vente.reference()));

        return vente;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageEncaissementsCaisse lister(
            UUID sessionId,
            int page,
            int taille) {

        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        sessions.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Caisse introuvable."));

        var resultats =
                encaissements.findBySession_IdOrderByCreeLeDescIdDesc(
                        sessionId, PageRequest.of(page, taille));

        return new PageEncaissementsCaisse(
                resultats.getContent().stream()
                        .map(e -> new EncaissementCaisseDto(
                                e.id,
                                e.venteId,
                                e.venteReference,
                                e.montant,
                                e.creeLe,
                                e.auteur))
                        .toList(),
                resultats.getNumber(),
                resultats.getSize(),
                resultats.getTotalElements());
    }
}