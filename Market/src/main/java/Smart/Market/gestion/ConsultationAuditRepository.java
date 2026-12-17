package Smart.Market.gestion;

import Smart.Market.commun.JournalAudit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
public class ConsultationAuditRepository {

    private final EntityManager em;

    public ConsultationAuditRepository(EntityManager em) {
        this.em = em;
    }

    public Page<JournalAudit> chercher(
            Instant debut,
            Instant fin,
            String acteur,
            String action,
            int page,
            int taille) {

        String filtres = " where j.creeLe >= :debut and j.creeLe < :fin";

        if (acteur != null) {
            filtres += " and j.acteur = :acteur";
        }
        if (action != null) {
            filtres += " and j.action = :action";
        }

        TypedQuery<JournalAudit> donnees = em.createQuery(
                "select j from JournalAudit j" + filtres
                        + " order by j.creeLe desc, j.id desc",
                JournalAudit.class);

        TypedQuery<Long> nombre = em.createQuery(
                "select count(j) from JournalAudit j" + filtres,
                Long.class);

        donnees.setParameter("debut", debut).setParameter("fin", fin);
        nombre.setParameter("debut", debut).setParameter("fin", fin);

        if (acteur != null) {
            donnees.setParameter("acteur", acteur);
            nombre.setParameter("acteur", acteur);
        }
        if (action != null) {
            donnees.setParameter("action", action);
            nombre.setParameter("action", action);
        }

        donnees.setFirstResult(page * taille).setMaxResults(taille);

        return new PageImpl<>(
                donnees.getResultList(),
                PageRequest.of(page, taille),
                nombre.getSingleResult());
    }
}