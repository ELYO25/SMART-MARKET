package Smart.Market.intelligence;

import Smart.Market.stock.SeuilStockRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IntelligenceService {

    private final IntelligenceRepository donnees;

    public IntelligenceService(IntelligenceRepository donnees) {
        this.donnees = donnees;
    }

    public record Proposition(
            UUID articleId,
            String reference,
            String designation,
            String unite,
            BigDecimal seuilMinimum,
            BigDecimal stockTheorique,
            BigDecimal quantiteCommandee,
            BigDecimal quantiteRecue,
            BigDecimal resteARecevoir,
            BigDecimal quantiteIndicative) {
    }

    public record PagePropositions(
            List<Proposition> propositions,
            int page,
            int taille,
            long total) {
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PagePropositions reapprovisionnement(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        Page<SeuilStockRepository.ArticleSousSeuil> resultat =
                donnees.articles(page, taille);

        List<UUID> ids = resultat.getContent().stream()
                .map(SeuilStockRepository.ArticleSousSeuil::getArticleId)
                .toList();

        var commandes = donnees.quantitesCommandees(ids);
        var receptions = donnees.quantitesRecues(ids);

        List<Proposition> propositions = resultat.getContent().stream()
                .map(article -> {
                    BigDecimal commande = commandes.getOrDefault(
                            article.getArticleId(), BigDecimal.ZERO);
                    BigDecimal recu = receptions.getOrDefault(
                            article.getArticleId(), BigDecimal.ZERO);
                    BigDecimal restant = commande.subtract(recu);

                    if (restant.signum() < 0) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Les réceptions dépassent les commandes approuvées "
                                        + "pour l'article " + article.getReference() + ".");
                    }

                    BigDecimal indicatif = article.getSeuilMinimum()
                            .subtract(article.getQuantite())
                            .subtract(restant)
                            .max(BigDecimal.ZERO);

                    return new Proposition(
                            article.getArticleId(),
                            article.getReference(),
                            article.getDesignation(),
                            article.getUnite(),
                            article.getSeuilMinimum(),
                            article.getQuantite(),
                            commande,
                            recu,
                            restant,
                            indicatif);
                })
                .toList();

        return new PagePropositions(
                propositions,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }
}