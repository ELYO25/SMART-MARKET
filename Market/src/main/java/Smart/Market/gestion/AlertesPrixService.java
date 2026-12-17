package Smart.Market.gestion;

import Smart.Market.catalogue.Article;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AlertesPrixService {

    private final AlertesPrixRepository alertes;

    public AlertesPrixService(AlertesPrixRepository alertes) {
        this.alertes = alertes;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageAlertesPrix lister(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        Page<Article> resultat = alertes.trouverAlertes(PageRequest.of(page, taille));

        List<AlertePrix> lignes = resultat.getContent().stream()
                .map(article -> new AlertePrix(
                        article.getId(),
                        article.getReference(),
                        article.getDesignation(),
                        article.getUnite(),
                        article.getPrixVente(),
                        article.getCoutAchat(),
                        article.getCoutAchat().subtract(article.getPrixVente())))
                .toList();

        return new PageAlertesPrix(
                lignes, resultat.getNumber(), resultat.getSize(), resultat.getTotalElements());
    }
}