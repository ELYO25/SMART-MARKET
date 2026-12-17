package Smart.Market.intelligence;

import Smart.Market.catalogue.Article;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PrevisionService {

    private static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");

    private final PrevisionRepository donnees;

    public PrevisionService(PrevisionRepository donnees) {
        this.donnees = donnees;
    }

    public record LignePrevision(
            UUID articleId,
            String reference,
            String designation,
            String unite,
            BigDecimal quantiteVendue,
            boolean historiqueAutresUnites,
            BigDecimal moyenneParJour,
            BigDecimal quantiteEstimee,
            String statut) {
    }

    public record PagePrevisions(
            LocalDate du,
            LocalDate au,
            String fuseau,
            int joursHistorique,
            int joursPrevision,
            List<LignePrevision> articles,
            int page,
            int taille,
            long total) {
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PagePrevisions lister(
            int joursHistorique,
            int joursPrevision,
            int page,
            int taille) {

        if (joursHistorique < 1 || joursHistorique > 365
                || joursPrevision < 1 || joursPrevision > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les durées doivent être comprises entre 1 et 365 jours.");
        }

        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        LocalDate aujourdHui = LocalDate.now(FUSEAU);
        LocalDate du = aujourdHui.minusDays(joursHistorique);
        LocalDate au = aujourdHui.minusDays(1);

        Page<Article> resultat = donnees.articlesActifs(
                PageRequest.of(page, taille));

        List<UUID> ids = resultat.getContent().stream()
                .map(Article::getId)
                .toList();

        Map<UUID, Map<String, BigDecimal>> ventesParArticle = new HashMap<>();

        if (!ids.isEmpty()) {
            var ventes = donnees.ventes(
                    du.atStartOfDay(FUSEAU).toInstant(),
                    aujourdHui.atStartOfDay(FUSEAU).toInstant(),
                    ids);

            for (var vente : ventes) {
                ventesParArticle
                        .computeIfAbsent(vente.getArticleId(), id -> new HashMap<>())
                        .put(vente.getUnite(), vente.getQuantite());
            }
        }

        List<LignePrevision> articles = resultat.getContent().stream()
                .map(article -> {
                    Map<String, BigDecimal> parUnite = ventesParArticle.getOrDefault(
                            article.getId(), Map.of());

                    BigDecimal quantite = parUnite.getOrDefault(
                            article.getUnite(), BigDecimal.ZERO);

                    boolean autresUnites = parUnite.keySet().stream()
                            .anyMatch(unite -> !unite.equals(article.getUnite()));

                    BigDecimal moyenne = null;
                    BigDecimal estimation = null;
                    String statut;

                    if (autresUnites) {
                        statut = "UNITES_DIFFERENTES";
                    } else if (quantite.signum() == 0) {
                        statut = "AUCUNE_VENTE";
                    } else {
                        statut = "ESTIMATION_DISPONIBLE";

                        moyenne = quantite.divide(
                                BigDecimal.valueOf(joursHistorique),
                                6,
                                RoundingMode.HALF_UP);

                        estimation = quantite
                                .multiply(BigDecimal.valueOf(joursPrevision))
                                .divide(
                                        BigDecimal.valueOf(joursHistorique),
                                        3,
                                        RoundingMode.CEILING);
                    }

                    return new LignePrevision(
                            article.getId(),
                            article.getReference(),
                            article.getDesignation(),
                            article.getUnite(),
                            quantite,
                            autresUnites,
                            moyenne,
                            estimation,
                            statut);
                })
                .toList();

        return new PagePrevisions(
                du,
                au,
                FUSEAU.getId(),
                joursHistorique,
                joursPrevision,
                articles,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }
}