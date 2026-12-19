package Smart.Market.intelligence;

import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class ConseilPrixService {
    private static final BigDecimal CENT = new BigDecimal("100");
    private static final BigDecimal MAX_PRIX = new BigDecimal("99999999999999999.99");
    private final ArticleRepository articles;

    public ConseilPrixService(ArticleRepository articles) {
        this.articles = articles;
    }

    public record Simulation(String scenario, BigDecimal prix,
                             BigDecimal margeUnitaire, BigDecimal tauxMarge) {
    }

    public record Conseil(UUID articleId, String reference, String designation,
                          String unite, long versionArticle, boolean articleActif,
                          BigDecimal coutAchat, BigDecimal prixActuel,
                          BigDecimal tauxMargeCible, BigDecimal prixSuggere,
                          List<Simulation> simulations, String explication) {
    }

    @Transactional(readOnly = true)
    public Conseil calculer(UUID articleId, BigDecimal tauxMargeCible) {
        if (articleId == null || tauxMargeCible == null
                || tauxMargeCible.signum() < 0 || tauxMargeCible.compareTo(CENT) >= 0) {
            throw erreur(HttpStatus.BAD_REQUEST, "La marge cible doit être comprise entre 0 et moins de 100 %.");
        }

        BigDecimal taux;
        try {
            taux = tauxMargeCible.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw erreur(HttpStatus.BAD_REQUEST, "La marge cible accepte au maximum deux décimales.");
        }
        Article article = articles.findById(articleId)
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Article introuvable."));
        BigDecimal cout = article.getCoutAchat();
        BigDecimal prix = article.getPrixVente();
        if (cout == null || prix == null || cout.signum() < 0 || prix.signum() < 0) {
            throw new IllegalStateException("Prix ou coût d'article invalide.");
        }
        if (cout.signum() == 0) {
            throw erreur(HttpStatus.CONFLICT, "Renseigne un coût d'achat positif avant de calculer une suggestion.");
        }

        BigDecimal suggere = cout.divide(CENT.subtract(taux), 0, RoundingMode.CEILING)
                .multiply(CENT).setScale(2);
        if (suggere.compareTo(MAX_PRIX) > 0) {
            throw erreur(HttpStatus.CONFLICT, "Le prix suggéré dépasse le maximum accepté par le catalogue.");
        }

        List<Simulation> simulations = List.of(
                simulation("-5 %", prix.multiply(new BigDecimal("0.95")), cout),
                simulation("Actuel", prix, cout),
                simulation("+5 %", prix.multiply(new BigDecimal("1.05")), cout));
        return new Conseil(article.getId(), article.getReference(), article.getDesignation(),
                article.getUnite(), article.getVersion(), article.isActif(), cout, prix,
                taux, suggere, simulations,
                "Prix calculé avec le coût actuel et la marge cible, arrondi au multiple supérieur de 100 Ar. "
                        + "Les simulations indiquent la marge par unité à demande constante, sans appliquer de prix.");
    }

    private Simulation simulation(String scenario, BigDecimal montant, BigDecimal cout) {
        BigDecimal prix = montant.setScale(2, RoundingMode.HALF_UP);
        BigDecimal marge = prix.subtract(cout);
        BigDecimal taux = prix.signum() == 0 ? null
                : marge.multiply(CENT).divide(prix, 2, RoundingMode.HALF_UP);
        return new Simulation(scenario, prix, marge, taux);
    }

    private ResponseStatusException erreur(HttpStatus statut, String message) {
        return new ResponseStatusException(statut, message);
    }
}
