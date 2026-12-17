package Smart.Market.stock;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
public class JournalStockRepository {

    private final EntityManager em;

    public JournalStockRepository(EntityManager em) {
        this.em = em;
    }

    public Page<MouvementStock> chercher(
            Instant debut,
            Instant fin,
            UUID articleId,
            MouvementStock.Type type,
            int page,
            int taille) {

        String filtres = " where m.creeLe >= :debut and m.creeLe < :fin";

        if (articleId != null) {
            filtres += " and m.article.id = :articleId";
        }

        if (type != null) {
            filtres += " and m.type = :type";
        }

        TypedQuery<MouvementStock> donnees = em.createQuery(
                "select m from MouvementStock m "
                        + "join fetch m.article "
                        + "left join fetch m.lot"
                        + filtres
                        + " order by m.creeLe desc, m.id desc",
                MouvementStock.class);

        TypedQuery<Long> nombre = em.createQuery(
                "select count(m) from MouvementStock m" + filtres,
                Long.class);

        donnees.setParameter("debut", debut).setParameter("fin", fin);
        nombre.setParameter("debut", debut).setParameter("fin", fin);

        if (articleId != null) {
            donnees.setParameter("articleId", articleId);
            nombre.setParameter("articleId", articleId);
        }

        if (type != null) {
            donnees.setParameter("type", type);
            nombre.setParameter("type", type);
        }

        donnees.setFirstResult(page * taille).setMaxResults(taille);

        return new PageImpl<>(
                donnees.getResultList(),
                PageRequest.of(page, taille),
                nombre.getSingleResult());
    }
}