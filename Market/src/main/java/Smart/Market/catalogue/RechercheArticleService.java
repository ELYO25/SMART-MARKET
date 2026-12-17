package Smart.Market.catalogue;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RechercheArticleService {

    private final RechercheArticleRepository articles;

    public RechercheArticleService(RechercheArticleRepository articles) {
        this.articles = articles;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageRecherche chercher(String texte, int page, int taille) {
        if (texte == null || texte.isBlank() || texte.trim().length() > 200) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La recherche doit contenir entre 1 et 200 caractères.");
        }

        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        String motif = "%" + texte.trim()
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_") + "%";

        Page<Article> resultat = articles.rechercher(motif, PageRequest.of(page, taille));

        List<ResultatRecherche> lignes = resultat.getContent().stream()
                .map(article -> new ResultatRecherche(
                        article.getId(),
                        article.getReference(),
                        article.getDesignation(),
                        article.getUnite(),
                        article.getPrixVente()))
                .toList();

        return new PageRecherche(
                lignes, resultat.getNumber(), resultat.getSize(), resultat.getTotalElements());
    }
}