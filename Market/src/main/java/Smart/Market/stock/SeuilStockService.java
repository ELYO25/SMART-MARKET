package Smart.Market.stock;

import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SeuilStockService {

    private final ArticleRepository articles;
    private final SeuilStockRepository seuils;
    private final JournalAuditRepository journal;
    private final EntityManager entityManager;

    public SeuilStockService(
            ArticleRepository articles,
            SeuilStockRepository seuils,
            JournalAuditRepository journal,
            EntityManager entityManager) {
        this.articles = articles;
        this.seuils = seuils;
        this.journal = journal;
        this.entityManager = entityManager;
    }

    public record DemandeSeuil(BigDecimal seuilMinimum) {
    }

    public record SeuilDto(UUID articleId, BigDecimal seuilMinimum) {
    }

    public record PageAlertes(List<AlerteSeuil> alertes, int page, int taille, long total) {
    }

    @Transactional
    public SeuilDto definir(UUID articleId, DemandeSeuil demande, String auteur) {
        if (demande == null || demande.seuilMinimum() == null
                || demande.seuilMinimum().signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le seuil doit être supérieur ou égal à zéro.");
        }

        BigDecimal valeur;
        try {
            valeur = demande.seuilMinimum().setScale(3, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le seuil accepte au maximum trois décimales.");
        }
        if (valeur.precision() > 19) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le seuil est trop élevé.");
        }

        Article article = articles.verrouillerParId(articleId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article introuvable."));

        var existant = seuils.findById(articleId);
        if (existant.isPresent()) {
            SeuilStock seuil = existant.get();
            if (seuil.getSeuilMinimum().compareTo(valeur) != 0) {
                BigDecimal ancien = seuil.getSeuilMinimum();
                seuil.setSeuilMinimum(valeur);
                auditer(articleId, auteur, ancien.toPlainString(), valeur);
            }
        } else {
            entityManager.persist(new SeuilStock(article, valeur));
            auditer(articleId, auteur, "non défini", valeur);
        }

        return new SeuilDto(articleId, valeur);
    }

    @Transactional(readOnly = true)
    public SeuilDto obtenir(UUID articleId) {
        SeuilStock seuil = seuils.findById(articleId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Seuil non défini ou article introuvable."));
        return new SeuilDto(articleId, seuil.getSeuilMinimum());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageAlertes alertes(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        Page<SeuilStockRepository.ArticleSousSeuil> resultat =
                seuils.trouverAlertes(PageRequest.of(page, taille));

        List<AlerteSeuil> lignes = resultat.getContent().stream()
                .map(article -> new AlerteSeuil(
                        article.getArticleId(),
                        article.getReference(),
                        article.getDesignation(),
                        article.getUnite(),
                        article.getSeuilMinimum(),
                        article.getQuantite(),
                        article.getQuantite().signum() <= 0 ? "RUPTURE" : "SOUS_SEUIL"))
                .toList();

        return new PageAlertes(lignes, resultat.getNumber(),
                resultat.getSize(), resultat.getTotalElements());
    }

    private void auditer(UUID articleId, String auteur, String ancien, BigDecimal valeur) {
        journal.save(new JournalAudit(
                auteur, "MODIFICATION_SEUIL_STOCK", "Article", articleId.toString(),
                "Ancien seuil : " + ancien + " ; nouveau seuil : " + valeur.toPlainString()));
    }
}