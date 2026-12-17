package Smart.Market.gestion;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ArticlesDormantsService {

    private final ArticlesDormantsRepository rapports;

    public ArticlesDormantsService(ArticlesDormantsRepository rapports) {
        this.rapports = rapports;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageArticlesDormants lister(int jours, int page, int taille) {
        if (jours < 1 || jours > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le délai doit être compris entre 1 et 365 jours.");
        }

        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        Instant maintenant = Instant.now();
        Instant depuis = maintenant.minus(Duration.ofDays(jours));

        Page<ArticlesDormantsRepository.ArticleStock> resultat =
                rapports.chercher(depuis, PageRequest.of(page, taille));

        List<ArticleDormant> lignes = resultat.getContent().stream()
                .map(article -> new ArticleDormant(
                        article.getArticleId(),
                        article.getReference(),
                        article.getDesignation(),
                        article.getUnite(),
                        article.getActif(),
                        article.getQuantite(),
                        article.getCoutAchat(),
                        article.getQuantite().multiply(article.getCoutAchat())))
                .toList();

        return new PageArticlesDormants(
                maintenant,
                depuis,
                jours,
                lignes,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }
}