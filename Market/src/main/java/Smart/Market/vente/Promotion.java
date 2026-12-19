package Smart.Market.vente;

import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
import Smart.Market.commun.JournalAudit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Entity
@Table(name = "promotion_article")
public class Promotion {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    UUID cleOperation;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false, updatable = false)
    Article article;
    @Column(name = "prix_promotionnel", nullable = false, precision = 19, scale = 2, updatable = false)
    BigDecimal prixPromotionnel;
    @Column(name = "date_debut", nullable = false, updatable = false)
    LocalDate debut;
    @Column(name = "date_fin", nullable = false, updatable = false)
    LocalDate fin;
    @Column(name = "cree_par", nullable = false, length = 150, updatable = false)
    String auteur;
    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    protected Promotion() {
    }

    Promotion(UUID cleOperation, Article article, BigDecimal prixPromotionnel,
              LocalDate debut, LocalDate fin, String auteur) {
        this.cleOperation = cleOperation;
        this.article = article;
        this.prixPromotionnel = prixPromotionnel;
        this.debut = debut;
        this.fin = fin;
        this.auteur = auteur;
        this.creeLe = Instant.now();
    }
}

@Service
class PromotionService {
    static final ZoneId FUSEAU = ZoneId.of("Indian/Antananarivo");
    private final ArticleRepository articles;
    private final EntityManager em;

    PromotionService(ArticleRepository articles, EntityManager em) {
        this.articles = articles;
        this.em = em;
    }

    record Demande(UUID cleOperation, UUID articleId, BigDecimal prixPromotionnel,
                   LocalDate debut, LocalDate fin) {
    }

    record Resultat(UUID id, UUID cleOperation, UUID articleId, BigDecimal prixPromotionnel,
                    LocalDate debut, LocalDate fin, String auteur, Instant creeLe) {
    }

    record Prix(UUID articleId, BigDecimal prixNormal, BigDecimal prixApplicable,
                UUID promotionId, LocalDate dateReference) {
    }

    @Transactional
    public Resultat creer(Demande demande, String auteur) {
        if (demande == null || demande.cleOperation() == null || demande.articleId() == null
                || demande.debut() == null || demande.fin() == null
                || demande.debut().getYear() < 1900 || demande.fin().getYear() > 9998
                || demande.fin().isBefore(demande.debut())
                || auteur == null || auteur.isBlank() || auteur.trim().length() > 150) {
            throw erreur(HttpStatus.BAD_REQUEST, "Données de promotion invalides.");
        }
        BigDecimal prix = montant(demande.prixPromotionnel());
        String acteur = auteur.trim();
        em.createNativeQuery("select 1 from pg_advisory_xact_lock(hashtextextended(:cle, 17584))")
                .setParameter("cle", demande.cleOperation().toString()).getSingleResult();
        var deja = em.createQuery("select p from Promotion p where p.cleOperation = :cle", Promotion.class)
                .setParameter("cle", demande.cleOperation()).getResultList();
        if (!deja.isEmpty()) {
            Promotion p = deja.get(0);
            if (!p.article.getId().equals(demande.articleId())
                    || p.prixPromotionnel.compareTo(prix) != 0
                    || !p.debut.equals(demande.debut()) || !p.fin.equals(demande.fin())
                    || !p.auteur.equals(acteur)) {
                throw erreur(HttpStatus.CONFLICT, "Cette clé correspond à une autre promotion.");
            }
            return resultat(p);
        }
        Article article = articles.verrouillerParId(demande.articleId())
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Article introuvable."));
        if (!article.isActif() || prix.compareTo(article.getPrixVente()) >= 0) {
            throw erreur(HttpStatus.CONFLICT, "L'article doit être actif et le prix promotionnel inférieur au prix actuel.");
        }
        long chevauchements = em.createQuery(
                        "select count(p) from Promotion p where p.article.id = :article "
                                + "and p.debut <= :fin and p.fin >= :debut", Long.class)
                .setParameter("article", demande.articleId())
                .setParameter("debut", demande.debut())
                .setParameter("fin", demande.fin()).getSingleResult();
        if (chevauchements != 0) {
            throw erreur(HttpStatus.CONFLICT, "Une promotion existe déjà sur cette période.");
        }
        Promotion promotion = new Promotion(demande.cleOperation(), article, prix,
                demande.debut(), demande.fin(), acteur);
        em.persist(promotion);
        em.flush();
        em.persist(new JournalAudit(acteur, "CREATION_PROMOTION", "Promotion",
                promotion.id.toString(), "Article " + article.getId() + " ; prix "
                + prix.toPlainString() + " Ar ; du " + promotion.debut + " au " + promotion.fin));
        return resultat(promotion);
    }

    @Transactional(readOnly = true)
    public Prix prix(UUID articleId) {
        if (articleId == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Article obligatoire.");
        }
        Article article = articles.findById(articleId)
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Article introuvable."));
        if (!article.isActif()) {
            throw erreur(HttpStatus.CONFLICT, "Article désactivé.");
        }
        LocalDate date = LocalDate.now(FUSEAU);
        Promotion promotion = active(em, articleId, date);
        if (promotion != null && promotion.prixPromotionnel.compareTo(article.getPrixVente()) >= 0) {
            promotion = null;
        }
        return new Prix(articleId, article.getPrixVente(),
                promotion == null ? article.getPrixVente() : promotion.prixPromotionnel,
                promotion == null ? null : promotion.id, date);
    }

    static Promotion active(EntityManager em, UUID articleId, LocalDate date) {
        var promotions = em.createQuery(
                        "select p from Promotion p where p.article.id = :article "
                                + "and p.debut <= :date and p.fin >= :date", Promotion.class)
                .setParameter("article", articleId).setParameter("date", date)
                .setMaxResults(2).getResultList();
        if (promotions.size() > 1) {
            throw erreur(HttpStatus.CONFLICT, "Plusieurs promotions actives : contrôle nécessaire.");
        }
        return promotions.isEmpty() ? null : promotions.get(0);
    }

    private BigDecimal montant(BigDecimal valeur) {
        if (valeur == null || valeur.signum() < 0) {
            throw erreur(HttpStatus.BAD_REQUEST, "Prix promotionnel invalide.");
        }
        try {
            BigDecimal resultat = valeur.setScale(2, RoundingMode.UNNECESSARY);
            if (resultat.precision() > 19) {
                throw erreur(HttpStatus.BAD_REQUEST, "Prix promotionnel trop élevé.");
            }
            return resultat;
        } catch (ArithmeticException exception) {
            throw erreur(HttpStatus.BAD_REQUEST, "Deux décimales au maximum.");
        }
    }

    private Resultat resultat(Promotion p) {
        return new Resultat(p.id, p.cleOperation, p.article.getId(), p.prixPromotionnel,
                p.debut, p.fin, p.auteur, p.creeLe);
    }

    private static ResponseStatusException erreur(HttpStatus statut, String message) {
        return new ResponseStatusException(statut, message);
    }
}

@RestController
@RequestMapping("/api/ventes/promotions")
class PromotionController {
    private final PromotionService service;

    PromotionController(PromotionService service) {
        this.service = service;
    }

    @PostMapping
    public PromotionService.Resultat creer(@RequestBody PromotionService.Demande demande,
                                            Authentication authentification) {
        return service.creer(demande, authentification.getName());
    }

    @GetMapping("/prix")
    public PromotionService.Prix prix(@RequestParam("articleId") UUID articleId) {
        return service.prix(articleId);
    }
}