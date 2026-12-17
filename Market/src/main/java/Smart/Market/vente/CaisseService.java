package Smart.Market.vente;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CaisseService {

    private final SessionCaisseRepository sessions;
    private final MouvementCaisseRepository mouvements;
    private final JournalAuditRepository audit;
    private final EntityManager em;
    private final EncaissementCaisseRepository encaissements;

    public CaisseService(
            SessionCaisseRepository sessions,
            MouvementCaisseRepository mouvements,
            JournalAuditRepository audit,
            EntityManager em,
            EncaissementCaisseRepository encaissements) {
        this.sessions = sessions;
        this.mouvements = mouvements;
        this.audit = audit;
        this.em = em;
        this.encaissements = encaissements;
    }

    public record MouvementDto(
            UUID id,
            UUID cleOperation,
            UUID sessionId,
            MouvementCaisse.Type type,
            BigDecimal montant,
            String motif,
            String auteur,
            Instant creeLe) {}

    public record PageMouvements(
            List<MouvementDto> mouvements,
            int page,
            int taille,
            long total) {}

    @Transactional
    public EtatCaisse ouvrir(OuvertureCaisse demande, String auteur) {
        String acteur = texte(auteur, 150, "Auteur");

        if (demande == null || demande.cleOperation() == null) {
            throw erreur(
                    HttpStatus.BAD_REQUEST, "Clé d'ouverture obligatoire.");
        }

        BigDecimal fond = montant(demande.fondInitial(), true);
        var existante = sessions.findByCleOuverture(demande.cleOperation());

        if (existante.isPresent()) {
            SessionCaisse s = existante.get();

            if (!s.ouvertPar.equals(acteur)
                    || s.fondInitial.compareTo(fond) != 0) {
                throw erreur(
                        HttpStatus.CONFLICT, "Clé d'ouverture déjà utilisée.");
            }

            return etat(s);
        }

        if (sessions.findByCaisseOuverte("PRINCIPALE").isPresent()) {
            throw erreur(HttpStatus.CONFLICT, "Une caisse est déjà ouverte.");
        }

        SessionCaisse session = sessions.save(
                new SessionCaisse(demande.cleOperation(), fond, acteur));

        em.flush();

        auditer(
                acteur,
                "OUVERTURE_CAISSE",
                session.id,
                "Fond initial : " + fond.toPlainString());

        return etat(session);
    }

    @Transactional
    public MouvementDto enregistrer(
            UUID id,
            SaisieMouvementCaisse demande,
            String auteur) {

        String acteur = texte(auteur, 150, "Auteur");

        if (demande == null
                || demande.cleOperation() == null
                || demande.type() == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Clé et type obligatoires.");
        }

        BigDecimal somme = montant(demande.montant(), false);
        String motif = texte(demande.motif(), 500, "Motif");
        SessionCaisse session = verrouiller(id);

        var precedent = mouvements.findByCleOperation(demande.cleOperation());

        if (precedent.isPresent()) {
            MouvementCaisse m = precedent.get();

            if (!m.session.getId().equals(id)
                    || m.type != demande.type()
                    || m.montant.compareTo(somme) != 0
                    || !m.motif.equals(motif)
                    || !m.creePar.equals(acteur)) {
                throw erreur(
                        HttpStatus.CONFLICT, "Clé de mouvement déjà utilisée.");
            }

            return dto(m);
        }

        if (session.fermeLe != null) {
            throw erreur(HttpStatus.CONFLICT, "La caisse est fermée.");
        }

        MouvementCaisse mouvement = mouvements.save(new MouvementCaisse(
                demande.cleOperation(),
                session,
                demande.type(),
                somme,
                motif,
                acteur));

        em.flush();

        auditer(
                acteur,
                "MOUVEMENT_CAISSE_MANUEL",
                session.id,
                demande.type() + " " + somme.toPlainString() + " : " + motif);

        return dto(mouvement);
    }

    @Transactional
    public EtatCaisse cloturer(UUID id, ClotureCaisse demande, String auteur) {
        String acteur = texte(auteur, 150, "Auteur");

        if (demande == null) {
            throw erreur(
                    HttpStatus.BAD_REQUEST, "Montant compté obligatoire.");
        }

        BigDecimal compte = montant(demande.montantCompte(), true);
        SessionCaisse session = verrouiller(id);

        if (session.fermeLe != null) {
            if (!session.fermePar.equals(acteur)
                    || session.montantCompte.compareTo(compte) != 0) {
                throw erreur(HttpStatus.CONFLICT, "La caisse est déjà fermée.");
            }

            return etat(session);
        }

        session.montantCompte = compte;
        session.fermePar = acteur;
        session.fermeLe = Instant.now();
        session.caisseOuverte = null;
        em.flush();

        EtatCaisse resultat = etat(session);

        auditer(
                acteur,
                "CLOTURE_CAISSE_MANUELLE",
                session.id,
                "Compté : " + compte.toPlainString()
                        + " ; écart : " + resultat.ecart().toPlainString());

        return resultat;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public EtatCaisse obtenir(UUID id) {
        return etat(sessions.findById(id)
                .orElseThrow(() ->
                        erreur(HttpStatus.NOT_FOUND, "Caisse introuvable.")));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public EtatCaisse courante() {
        return etat(sessions.findByCaisseOuverte("PRINCIPALE")
                .orElseThrow(() ->
                        erreur(HttpStatus.NOT_FOUND, "Aucune caisse ouverte.")));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageMouvements lister(UUID id, int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw erreur(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        sessions.findById(id)
                .orElseThrow(() ->
                        erreur(HttpStatus.NOT_FOUND, "Caisse introuvable."));

        var resultat = mouvements.findBySession_IdOrderByCreeLeDescIdDesc(
                id, PageRequest.of(page, taille));

        return new PageMouvements(
                resultat.getContent().stream().map(this::dto).toList(),
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    private EtatCaisse etat(SessionCaisse s) {
        BigDecimal entrees =
                mouvements.total(s.id, MouvementCaisse.Type.ENTREE);

        BigDecimal sorties =
                mouvements.total(s.id, MouvementCaisse.Type.SORTIE);

        BigDecimal soldeManuel =
                s.fondInitial.add(entrees).subtract(sorties);

        BigDecimal totalVentes = encaissements.total(s.id);
        BigDecimal solde = soldeManuel.add(totalVentes);

        return new EtatCaisse(
                s.id,
                s.fermeLe == null,
                s.ouvertLe,
                s.ouvertPar,
                s.fondInitial,
                entrees,
                sorties,
                totalVentes,
                soldeManuel,
                solde,
                s.fermeLe,
                s.fermePar,
                s.montantCompte,
                s.montantCompte == null
                        ? null
                        : s.montantCompte.subtract(soldeManuel),
                s.montantCompte == null
                        ? null
                        : s.montantCompte.subtract(solde));
    }

    private MouvementDto dto(MouvementCaisse m) {
        return new MouvementDto(
                m.id,
                m.cleOperation,
                m.session.getId(),
                m.type,
                m.montant,
                m.motif,
                m.creePar,
                m.creeLe);
    }

    private SessionCaisse verrouiller(UUID id) {
        if (id == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Identifiant obligatoire.");
        }

        return sessions.verrouiller(id)
                .orElseThrow(() ->
                        erreur(HttpStatus.NOT_FOUND, "Caisse introuvable."));
    }

    private BigDecimal montant(BigDecimal valeur, boolean zeroAccepte) {
        if (valeur == null
                || valeur.signum() < 0
                || (!zeroAccepte && valeur.signum() == 0)) {
            throw erreur(HttpStatus.BAD_REQUEST, "Montant invalide.");
        }

        try {
            BigDecimal resultat = valeur.setScale(
                    2, RoundingMode.UNNECESSARY);

            if (resultat.precision() > 19) {
                throw erreur(HttpStatus.BAD_REQUEST, "Montant trop élevé.");
            }

            return resultat;
        } catch (ArithmeticException exception) {
            throw erreur(
                    HttpStatus.BAD_REQUEST, "Deux décimales au maximum.");
        }
    }

    private String texte(String valeur, int max, String champ) {
        if (valeur == null
                || valeur.isBlank()
                || valeur.trim().length() > max) {
            throw erreur(HttpStatus.BAD_REQUEST, champ + " invalide.");
        }

        return valeur.trim();
    }

    private void auditer(
            String acteur, String action, UUID id, String details) {
        audit.save(new JournalAudit(
                acteur,
                action,
                "SessionCaisse",
                id.toString(),
                details));
    }

    private ResponseStatusException erreur(
            HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}