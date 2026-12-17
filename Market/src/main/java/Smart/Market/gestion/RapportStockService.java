package Smart.Market.gestion;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RapportStockService {

    private final RapportStockRepository rapports;

    public RapportStockService(RapportStockRepository rapports) {
        this.rapports = rapports;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageEtatStock lister(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        Page<RapportStockRepository.ArticleStock> resultat =
                rapports.articles(PageRequest.of(page, taille));

        List<EtatStockArticle> articles = resultat.getContent().stream()
                .map(article -> new EtatStockArticle(
                        article.getArticleId(),
                        article.getReference(),
                        article.getDesignation(),
                        article.getUnite(),
                        article.getActif(),
                        article.getQuantite(),
                        article.getCoutAchat(),
                        article.getQuantite().multiply(article.getCoutAchat())))
                .toList();

        return new PageEtatStock(
                articles,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements(),
                rapports.valeurIndicativeTotale());
    }
}