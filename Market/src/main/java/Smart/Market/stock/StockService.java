package Smart.Market.stock;

import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StockService {

    private final ArticleRepository articleRepository;
    private final StockRepository stockRepository;
    private final JournalAuditRepository journalAuditRepository;
    private final EntityManager entityManager;

    public StockService(
            ArticleRepository articleRepository,
            StockRepository stockRepository,
            JournalAuditRepository journalAuditRepository,
            EntityManager entityManager) {
        this.articleRepository = articleRepository;
        this.stockRepository = stockRepository;
        this.journalAuditRepository = journalAuditRepository;
        this.entityManager = entityManager;
    }

    public record DemandeLot(UUID articleId, String numero, LocalDate dateLimite) {
    }

    public record LotDto(
            UUID id,
            UUID articleId,
            String numero,
            LocalDate dateLimite,
            BigDecimal stock) {
    }

    public record DemandeMouvement(
            UUID cleOperation,
            UUID articleId,
            UUID lotId,
            MouvementStock.Type type,
            BigDecimal quantite,
            String motif) {
    }

    public record MouvementDto(
            UUID id,
            UUID cleOperation,
            UUID articleId,
            UUID lotId,
            MouvementStock.Type type,
            BigDecimal variation,
            String motif,
            String auteur,
            Instant creeLe) {
    }

    public record StockDto(
            UUID articleId,
            String reference,
            String unite,
            BigDecimal quantiteTotale,
            BigDecimal quantiteSansLot) {
    }

    public record PageLots(List<LotDto> lots, int page, int taille, long total) {
    }

    public record PageMouvements(
            List<MouvementDto> mouvements,
            int page,
            int taille,
            long total) {
    }

    @Transactional
    public LotDto creerLot(DemandeLot demande) {
        if (demande.articleId() == null) {
            throw new IllegalArgumentException("L'article est obligatoire.");
        }

        String numero = texte(demande.numero(), "Le numéro du lot", 100);
        Article article = verrouillerArticle(demande.articleId());

        if (!article.isActif()) {
            throw new IllegalArgumentException(
                    "Impossible de créer un lot pour un article désactivé.");
        }

        Lot lot = new Lot(article, numero, demande.dateLimite());
        entityManager.persist(lot);
        entityManager.flush();

        return lotDto(lot);
    }

    @Transactional
    public MouvementDto enregistrer(DemandeMouvement demande, String auteur) {
        if (demande.cleOperation() == null
                || demande.articleId() == null
                || demande.type() == null) {
            throw new IllegalArgumentException(
                    "La clé d'opération, l'article et le type sont obligatoires.");
        }

        String motif = texte(demande.motif(), "Le motif", 500);
        String auteurValide = texte(auteur, "L'auteur", 150);
        BigDecimal quantite = quantite(demande.quantite());

        Article article = verrouillerArticle(demande.articleId());

        var precedent = stockRepository.findByCleOperation(demande.cleOperation());

        if (precedent.isPresent()) {
            MouvementStock mouvement = precedent.get();

            UUID ancienLotId = mouvement.getLot() == null
                    ? null
                    : mouvement.getLot().getId();

            boolean memeOperation =
                    mouvement.getArticle().getId().equals(demande.articleId())
                    && Objects.equals(ancienLotId, demande.lotId())
                    && mouvement.getType() == demande.type()
                    && mouvement.getVariation().abs().compareTo(quantite) == 0
                    && mouvement.getMotif().equals(motif)
                    && mouvement.getAuteur().equals(auteurValide);

            if (!memeOperation) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cette clé d'opération correspond déjà à un autre mouvement.");
            }

            return mouvementDto(mouvement);
        }

        if (!article.isActif() && demande.type().estEntree()) {
            throw new IllegalArgumentException(
                    "Une entrée est impossible sur un article désactivé.");
        }

        Lot lot = trouverLot(demande.lotId(), article);

        if (demande.type() == MouvementStock.Type.PEREMPTION) {
            if (lot == null || lot.getDateLimite() == null
                    || !lot.getDateLimite().isBefore(LocalDate.now())) {
                throw new IllegalArgumentException(
                        "La péremption nécessite un lot dont la date limite est passée.");
            }
        }

        if (demande.type() == MouvementStock.Type.STOCK_INITIAL) {
            boolean dejaInitialise = lot == null
                    ? stockRepository.existsByArticle_IdAndLotIsNullAndType(
                            article.getId(), MouvementStock.Type.STOCK_INITIAL)
                    : stockRepository.existsByArticle_IdAndLot_IdAndType(
                            article.getId(), lot.getId(), MouvementStock.Type.STOCK_INITIAL);

            if (dejaInitialise) {
                throw new IllegalArgumentException(
                        "Le stock initial de cet article ou lot a déjà été enregistré.");
            }
        }

        BigDecimal variation = demande.type().estEntree()
                ? quantite
                : quantite.negate();

        BigDecimal solde = lot == null
                ? stockRepository.soldeSansLot(article.getId())
                : stockRepository.soldeLot(lot.getId());

        if (solde.add(variation).signum() < 0) {
            throw new IllegalArgumentException(
                    "La sortie dépasse le stock disponible pour cet article ou ce lot.");
        }

        MouvementStock mouvement = new MouvementStock(
                demande.cleOperation(),
                article,
                lot,
                demande.type(),
                variation,
                motif,
                auteurValide);

        stockRepository.save(mouvement);
        entityManager.flush();

        journalAuditRepository.save(new JournalAudit(
                auteurValide,
                "MOUVEMENT_STOCK",
                "Article",
                article.getId().toString(),
                demande.type().name() + " : " + variation.toPlainString()));

        return mouvementDto(mouvement);
    }

    @Transactional(readOnly = true)
    public StockDto obtenirStock(UUID articleId) {
        Article article = trouverArticle(articleId);

        return new StockDto(
                article.getId(),
                article.getReference(),
                article.getUnite(),
                stockRepository.soldeArticle(articleId),
                stockRepository.soldeSansLot(articleId));
    }

    @Transactional(readOnly = true)
    public PageLots listerLots(UUID articleId, int page, int taille) {
        verifierPagination(page, taille);
        trouverArticle(articleId);

        List<Lot> lots = entityManager.createQuery(
                        "select l from Lot l where l.article.id = :articleId "
                                + "order by l.numero",
                        Lot.class)
                .setParameter("articleId", articleId)
                .setFirstResult(page * taille)
                .setMaxResults(taille)
                .getResultList();

        long total = entityManager.createQuery(
                        "select count(l) from Lot l where l.article.id = :articleId",
                        Long.class)
                .setParameter("articleId", articleId)
                .getSingleResult();

        return new PageLots(
                lots.stream().map(this::lotDto).toList(),
                page,
                taille,
                total);
    }

    @Transactional(readOnly = true)
    public PageMouvements listerMouvements(UUID articleId, int page, int taille) {
        verifierPagination(page, taille);
        trouverArticle(articleId);

        Page<MouvementStock> resultat =
                stockRepository.findByArticle_IdOrderByCreeLeDesc(
                        articleId, PageRequest.of(page, taille));

        return new PageMouvements(
                resultat.getContent().stream().map(this::mouvementDto).toList(),
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    private Article verrouillerArticle(UUID id) {
        return articleRepository.verrouillerParId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article introuvable."));
    }

    private Article trouverArticle(UUID id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article introuvable."));
    }

    private Lot trouverLot(UUID lotId, Article article) {
        if (lotId == null) {
            return null;
        }

        Lot lot = entityManager.find(Lot.class, lotId);

        if (lot == null || !lot.getArticle().getId().equals(article.getId())) {
            throw new IllegalArgumentException(
                    "Le lot est introuvable ou ne correspond pas à cet article.");
        }

        return lot;
    }

    private String texte(String valeur, String nom, int maximum) {
        if (valeur == null || valeur.isBlank() || valeur.trim().length() > maximum) {
            throw new IllegalArgumentException(
                    nom + " doit contenir entre 1 et " + maximum + " caractères.");
        }
        return valeur.trim();
    }

    private BigDecimal quantite(BigDecimal valeur) {
        if (valeur == null || valeur.signum() <= 0) {
            throw new IllegalArgumentException("La quantité doit être supérieure à zéro.");
        }

        try {
            BigDecimal resultat = valeur.setScale(3, RoundingMode.UNNECESSARY);

            if (resultat.precision() > 19) {
                throw new IllegalArgumentException("La quantité est trop élevée.");
            }

            return resultat;
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "La quantité ne peut pas avoir plus de trois décimales.", exception);
        }
    }

    private void verifierPagination(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Pagination invalide.");
        }
    }

    private LotDto lotDto(Lot lot) {
        return new LotDto(
                lot.getId(),
                lot.getArticle().getId(),
                lot.getNumero(),
                lot.getDateLimite(),
                stockRepository.soldeLot(lot.getId()));
    }

    private MouvementDto mouvementDto(MouvementStock mouvement) {
        return new MouvementDto(
                mouvement.getId(),
                mouvement.getCleOperation(),
                mouvement.getArticle().getId(),
                mouvement.getLot() == null ? null : mouvement.getLot().getId(),
                mouvement.getType(),
                mouvement.getVariation(),
                mouvement.getMotif(),
                mouvement.getAuteur(),
                mouvement.getCreeLe());
    }
}