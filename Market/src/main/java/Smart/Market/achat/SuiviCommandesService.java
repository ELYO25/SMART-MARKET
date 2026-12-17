package Smart.Market.achat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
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
public class SuiviCommandesService {

    private static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");

    private final SuiviCommandesRepository commandes;
    private final LignesARecevoirRepository lignes;

    public SuiviCommandesService(
            SuiviCommandesRepository commandes,
            LignesARecevoirRepository lignes) {
        this.commandes = commandes;
        this.lignes = lignes;
    }

    public record CommandeEnAttente(
            UUID id,
            String reference,
            UUID fournisseurId,
            String fournisseur,
            Instant approuveLe,
            Integer delaiLivraisonJours,
            LocalDate dateLivraisonPrevue,
            Boolean enRetard,
            Long joursRetard,
            List<LigneARecevoir> lignesRestantes) {
    }

    public record PageCommandesEnAttente(
            LocalDate dateDuJour,
            String fuseau,
            List<CommandeEnAttente> commandes,
            int page,
            int taille,
            long total) {
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageCommandesEnAttente lister(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        LocalDate aujourdHui = LocalDate.now(FUSEAU);

        Page<Commande> resultat = commandes.chercher(
                Commande.Statut.APPROUVEE,
                PageRequest.of(page, taille));

        List<UUID> ids = resultat.getContent().stream()
                .map(Commande::getId)
                .toList();

        Map<UUID, List<LigneARecevoir>> parCommande = new HashMap<>();

        if (!ids.isEmpty()) {
            for (var ligne : lignes.chercherParCommandes(
                    Commande.Statut.APPROUVEE, ids)) {
                BigDecimal restant = ligne.getQuantiteCommandee()
                        .subtract(ligne.getQuantiteRecue());

                LigneARecevoir detail = new LigneARecevoir(
                        ligne.getCommandeId(),
                        ligne.getCommandeReference(),
                        ligne.getFournisseur(),
                        ligne.getLigneId(),
                        ligne.getArticleId(),
                        ligne.getArticleReference(),
                        ligne.getDesignation(),
                        ligne.getUnite(),
                        ligne.getQuantiteCommandee(),
                        ligne.getQuantiteRecue(),
                        restant);

                parCommande.computeIfAbsent(
                        ligne.getCommandeId(),
                        id -> new ArrayList<>()).add(detail);
            }
        }

        List<CommandeEnAttente> reponse = resultat.getContent().stream()
                .map(commande -> {
                    if (commande.getApprouveLe() == null) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Date d'approbation absente pour la commande "
                                        + commande.getReference() + ".");
                    }

                    List<LigneARecevoir> restantes = parCommande.get(commande.getId());
                    if (restantes == null || restantes.isEmpty()) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Lignes restantes introuvables pour la commande "
                                        + commande.getReference() + ".");
                    }

                    Integer delai = commande.getFournisseur()
                            .getDelaiLivraisonJours();

                    LocalDate datePrevue = null;
                    Boolean enRetard = null;
                    Long joursRetard = null;

                    if (delai != null) {
                        datePrevue = commande.getApprouveLe()
                                .atZone(FUSEAU)
                                .toLocalDate()
                                .plusDays(delai);

                        enRetard = aujourdHui.isAfter(datePrevue);
                        joursRetard = Math.max(
                                0L,
                                ChronoUnit.DAYS.between(datePrevue, aujourdHui));
                    }

                    return new CommandeEnAttente(
                            commande.getId(),
                            commande.getReference(),
                            commande.getFournisseur().getId(),
                            commande.getFournisseurNom(),
                            commande.getApprouveLe(),
                            delai,
                            datePrevue,
                            enRetard,
                            joursRetard,
                            List.copyOf(restantes));
                })
                .toList();

        return new PageCommandesEnAttente(
                aujourdHui,
                FUSEAU.getId(),
                reponse,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }
}