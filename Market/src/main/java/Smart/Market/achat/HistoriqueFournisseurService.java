package Smart.Market.achat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HistoriqueFournisseurService {

    private static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");

    private final FournisseurRepository fournisseurs;
    private final HistoriqueFournisseurRepository rapports;

    public HistoriqueFournisseurService(
            FournisseurRepository fournisseurs,
            HistoriqueFournisseurRepository rapports) {
        this.fournisseurs = fournisseurs;
        this.rapports = rapports;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BilanFournisseur bilan(UUID fournisseurId, LocalDate du, LocalDate au) {
        verifierDates(du, au);

        Fournisseur fournisseur = fournisseurs.findById(fournisseurId)
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Fournisseur introuvable."));

        Instant debut = du.atStartOfDay(FUSEAU).toInstant();
        Instant fin = au.plusDays(1).atStartOfDay(FUSEAU).toInstant();

        var brouillons = rapports.total(
                fournisseurId, debut, fin, Commande.Statut.BROUILLON);
        var approuvees = rapports.total(
                fournisseurId, debut, fin, Commande.Statut.APPROUVEE);

        Map<String, BigDecimal> recus = new HashMap<>();

        for (var ligne : rapports.quantitesRecues(
                fournisseurId, debut, fin, Commande.Statut.APPROUVEE)) {
            recus.put(ligne.getUnite(), ligne.getQuantite());
        }

        List<VolumeFournisseur> volumes = rapports.quantitesCommandees(
                        fournisseurId, debut, fin, Commande.Statut.APPROUVEE)
                .stream()
                .map(ligne -> {
                    BigDecimal recu = recus.getOrDefault(ligne.getUnite(), BigDecimal.ZERO);
                    BigDecimal restant = ligne.getQuantite().subtract(recu);

                    if (restant.signum() < 0) {
                        throw erreur(
                                HttpStatus.CONFLICT,
                                "Les réceptions dépassent les quantités commandées.");
                    }

                    return new VolumeFournisseur(
                            ligne.getUnite(),
                            ligne.getQuantite(),
                            recu,
                            restant);
                })
                .toList();

        BigDecimal montant = approuvees.getMontant() == null
                ? BigDecimal.ZERO.setScale(2)
                : approuvees.getMontant();

        return new BilanFournisseur(
                fournisseurId,
                fournisseur.getNom(),
                du,
                au,
                FUSEAU.getId(),
                brouillons.getNombre(),
                approuvees.getNombre(),
                montant,
                volumes);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public HistoriqueFournisseur historique(
            UUID fournisseurId,
            LocalDate du,
            LocalDate au,
            int page,
            int taille) {
        verifierDates(du, au);

        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw erreur(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        fournisseurs.findById(fournisseurId)
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Fournisseur introuvable."));

        Page<Commande> resultat = rapports.historique(
                fournisseurId,
                du.atStartOfDay(FUSEAU).toInstant(),
                au.plusDays(1).atStartOfDay(FUSEAU).toInstant(),
                PageRequest.of(page, taille));

        List<CommandeService.ResumeCommande> commandes = resultat.getContent().stream()
                .map(commande -> new CommandeService.ResumeCommande(
                        commande.getId(),
                        commande.getVersion(),
                        commande.getReference(),
                        commande.getFournisseurNom(),
                        commande.getStatut(),
                        commande.getTotal(),
                        commande.getCreeLe()))
                .toList();

        return new HistoriqueFournisseur(
                commandes,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    private void verifierDates(LocalDate du, LocalDate au) {
        if (du == null || au == null || au.isBefore(du)
                || du.getYear() < 1900 || au.getYear() > 9998
                || ChronoUnit.DAYS.between(du, au) > 365) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Période invalide : indique jusqu'à 366 jours entre 1900 et 9998.");
        }
    }

    private ResponseStatusException erreur(HttpStatus statut, String message) {
        return new ResponseStatusException(statut, message);
    }
}