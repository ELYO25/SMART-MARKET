package Smart.Market.intelligence;

import Smart.Market.achat.Commande;
import Smart.Market.stock.SeuilStockRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
public class IntelligenceRepository {

    private final SeuilStockRepository seuils;
    private final EntityManager em;

    public IntelligenceRepository(SeuilStockRepository seuils, EntityManager em) {
        this.seuils = seuils;
        this.em = em;
    }

    public Page<SeuilStockRepository.ArticleSousSeuil> articles(int page, int taille) {
        return seuils.trouverAlertes(PageRequest.of(page, taille));
    }

    public Map<UUID, BigDecimal> quantitesCommandees(List<UUID> articleIds) {
        if (articleIds.isEmpty()) {
            return Map.of();
        }

        List<Tuple> lignes = em.createQuery(
                        "select l.article.id as articleId, "
                                + "sum(l.quantiteBase) as quantite "
                                + "from LigneCommande l "
                                + "where l.commande.statut = :statut "
                                + "and l.article.id in :articleIds "
                                + "group by l.article.id",
                        Tuple.class)
                .setParameter("statut", Commande.Statut.APPROUVEE)
                .setParameter("articleIds", articleIds)
                .getResultList();

        return convertir(lignes);
    }

    public Map<UUID, BigDecimal> quantitesRecues(List<UUID> articleIds) {
        if (articleIds.isEmpty()) {
            return Map.of();
        }

        List<Tuple> lignes = em.createQuery(
                        "select l.articleId as articleId, "
                                + "sum(l.quantite) as quantite "
                                + "from Reception r join r.lignes l "
                                + "where r.commande.statut = :statut "
                                + "and l.articleId in :articleIds "
                                + "group by l.articleId",
                        Tuple.class)
                .setParameter("statut", Commande.Statut.APPROUVEE)
                .setParameter("articleIds", articleIds)
                .getResultList();

        return convertir(lignes);
    }

    private Map<UUID, BigDecimal> convertir(List<Tuple> lignes) {
        Map<UUID, BigDecimal> resultats = new HashMap<>();

        for (Tuple ligne : lignes) {
            resultats.put(
                    ligne.get("articleId", UUID.class),
                    ligne.get("quantite", BigDecimal.class));
        }

        return resultats;
    }
}