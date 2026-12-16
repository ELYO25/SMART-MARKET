package Smart.Market.achat;

import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class EtatReceptionController {

    private final CommandeRepository commandes;
    private final EntityManager em;

    public EtatReceptionController(
            CommandeRepository commandes,
            EntityManager em) {
        this.commandes = commandes;
        this.em = em;
    }

    public record LigneEtat(
            UUID ligneCommandeId,
            UUID articleId,
            String reference,
            String designation,
            String unite,
            BigDecimal quantiteCommandee,
            BigDecimal quantiteRecue,
            BigDecimal quantiteRestante) {
    }

    public record EtatReception(
            UUID commandeId,
            String reference,
            Commande.Statut statut,
            List<LigneEtat> lignes) {
    }

    @GetMapping("/api/achats/commandes/{id}/etat-reception")
    @Transactional(readOnly = true)
    public EtatReception obtenir(@PathVariable("id") UUID id) {
        Commande commande = commandes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Commande introuvable."));

        List<Object[]> totaux = em.createQuery(
                        "select l.ligneCommandeId, sum(l.quantite) "
                                + "from Reception r join r.lignes l "
                                + "where r.commande.id = :commandeId "
                                + "group by l.ligneCommandeId",
                        Object[].class)
                .setParameter("commandeId", id)
                .getResultList();

        Map<UUID, BigDecimal> recus = new HashMap<>();

        for (Object[] total : totaux) {
            recus.put((UUID) total[0], (BigDecimal) total[1]);
        }

        List<LigneEtat> lignes = commande.getLignes().stream()
                .map(ligne -> {
                    BigDecimal recue = recus.getOrDefault(
                            ligne.getId(),
                            BigDecimal.ZERO);

                    return new LigneEtat(
                            ligne.getId(),
                            ligne.getArticle().getId(),
                            ligne.getArticleReference(),
                            ligne.getArticleDesignation(),
                            ligne.getUniteBase(),
                            ligne.getQuantiteBase(),
                            recue,
                            ligne.getQuantiteBase().subtract(recue));
                })
                .toList();

        return new EtatReception(
                commande.getId(),
                commande.getReference(),
                commande.getStatut(),
                lignes);
    }
}