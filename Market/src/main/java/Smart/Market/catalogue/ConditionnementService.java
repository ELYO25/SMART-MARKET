package Smart.Market.catalogue;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ConditionnementService {

    private final ArticleRepository articles;
    private final ConditionnementRepository conditionnements;
    private final JournalAuditRepository audit;
    private final EntityManager em;

    public ConditionnementService(
            ArticleRepository articles,
            ConditionnementRepository conditionnements,
            JournalAuditRepository audit,
            EntityManager em) {
        this.articles = articles;
        this.conditionnements = conditionnements;
        this.audit = audit;
        this.em = em;
    }

    public record Demande(
            String nom,
            BigDecimal quantiteParConditionnement,
            Boolean actif,
            Long version) {
    }

    public record DemandeConversion(BigDecimal quantite) {
    }

    public record ConditionnementDto(
            UUID id,
            long version,
            UUID articleId,
            String nom,
            String uniteBase,
            BigDecimal quantiteParConditionnement,
            boolean actif) {
    }

    public record PageConditionnements(
            List<ConditionnementDto> conditionnements,
            int page,
            int taille,
            long total) {
    }

    @Transactional
    public ConditionnementDto creer(UUID articleId, Demande demande, String auteur) {
        if (demande == null || demande.version() != null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Demande invalide.");
        }

        Article article = verrouillerArticle(articleId);

        if (!article.isActif()) {
            throw erreur(HttpStatus.CONFLICT, "L'article est désactivé.");
        }

        String nom = nom(demande.nom());
        String normalise = nom.toLowerCase(Locale.ROOT);
        BigDecimal quantite = decimalPositif(
                demande.quantiteParConditionnement(),
                "La quantité par conditionnement");

        if (conditionnements.findByArticle_IdAndNomNormalise(
                articleId, normalise).isPresent()) {
            throw erreur(HttpStatus.CONFLICT, "Ce conditionnement existe déjà.");
        }

        boolean actif = demande.actif() == null || demande.actif();

        Conditionnement conditionnement = new Conditionnement(
                article,
                nom,
                normalise,
                article.getUnite(),
                quantite,
                actif);

        em.persist(conditionnement);
        em.flush();

        auditer(auteur, "CREATION_CONDITIONNEMENT", conditionnement);
        return dto(conditionnement);
    }

    @Transactional
    public ConditionnementDto modifier(
            UUID articleId,
            UUID id,
            Demande demande,
            String auteur) {
        if (demande == null || demande.version() == null || demande.actif() == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Version et statut actif obligatoires.");
        }

        Article article = verrouillerArticle(articleId);
        Conditionnement conditionnement = trouver(articleId, id);

        if (conditionnement.getVersion() != demande.version().longValue()) {
            throw erreur(HttpStatus.CONFLICT, "Le conditionnement a changé. Recharge-le.");
        }

        String nom = nom(demande.nom());
        String normalise = nom.toLowerCase(Locale.ROOT);
        BigDecimal quantite = decimalPositif(
                demande.quantiteParConditionnement(),
                "La quantité par conditionnement");

        conditionnements.findByArticle_IdAndNomNormalise(articleId, normalise)
                .filter(autre -> !autre.getId().equals(id))
                .ifPresent(autre -> {
                    throw erreur(HttpStatus.CONFLICT, "Ce conditionnement existe déjà.");
                });

        if (!article.isActif() && demande.actif()) {
            throw erreur(HttpStatus.CONFLICT, "L'article est désactivé.");
        }

        conditionnement.appliquer(
                nom, normalise, article.getUnite(), quantite, demande.actif());

        em.flush();
        auditer(auteur, "MODIFICATION_CONDITIONNEMENT", conditionnement);
        return dto(conditionnement);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageConditionnements lister(UUID articleId, int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw erreur(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        articles.findById(articleId).orElseThrow(
                () -> erreur(HttpStatus.NOT_FOUND, "Article introuvable."));

        Page<Conditionnement> resultat =
                conditionnements.findByArticle_IdOrderByNomNormaliseAscIdAsc(
                        articleId, PageRequest.of(page, taille));

        return new PageConditionnements(
                resultat.getContent().stream().map(this::dto).toList(),
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ConversionConditionnement convertir(
            UUID articleId,
            UUID id,
            DemandeConversion demande) {
        if (demande == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "La quantité est obligatoire.");
        }

        Conditionnement conditionnement = trouver(articleId, id);
        Article article = conditionnement.getArticle();

        if (!article.isActif() || !conditionnement.isActif()) {
            throw erreur(HttpStatus.CONFLICT, "Article ou conditionnement désactivé.");
        }

        if (!conditionnement.getUniteBase().equals(article.getUnite())) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "L'unité de l'article a changé. Mets à jour le conditionnement.");
        }

        BigDecimal quantite = decimalPositif(demande.quantite(), "La quantité");
        BigDecimal quantiteBase;

        try {
            quantiteBase = quantite
                    .multiply(conditionnement.getQuantiteParConditionnement())
                    .setScale(3, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "La conversion dépasse trois décimales en unité de base.");
        }

        if (quantiteBase.precision() > 19) {
            throw erreur(HttpStatus.BAD_REQUEST, "La quantité convertie est trop élevée.");
        }

        return new ConversionConditionnement(
                conditionnement.getId(),
                conditionnement.getVersion(),
                conditionnement.getNom(),
                conditionnement.getUniteBase(),
                conditionnement.getQuantiteParConditionnement(),
                quantite,
                quantiteBase);
    }

    private Article verrouillerArticle(UUID id) {
        return articles.verrouillerParId(id)
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Article introuvable."));
    }

    private Conditionnement trouver(UUID articleId, UUID id) {
        Conditionnement conditionnement = conditionnements.findById(id)
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Conditionnement introuvable."));

        if (!conditionnement.getArticle().getId().equals(articleId)) {
            throw erreur(HttpStatus.NOT_FOUND, "Conditionnement introuvable.");
        }

        return conditionnement;
    }

    private String nom(String valeur) {
        if (valeur == null || valeur.isBlank() || valeur.trim().length() > 100) {
            throw erreur(HttpStatus.BAD_REQUEST, "Nom de conditionnement invalide.");
        }
        return valeur.trim();
    }

    private BigDecimal decimalPositif(BigDecimal valeur, String nom) {
        if (valeur == null || valeur.signum() <= 0) {
            throw erreur(HttpStatus.BAD_REQUEST, nom + " doit être supérieure à zéro.");
        }

        try {
            BigDecimal resultat = valeur.setScale(3, RoundingMode.UNNECESSARY);
            if (resultat.precision() > 19) {
                throw erreur(HttpStatus.BAD_REQUEST, nom + " est trop élevée.");
            }
            return resultat;
        } catch (ArithmeticException exception) {
            throw erreur(HttpStatus.BAD_REQUEST, nom + " accepte au maximum trois décimales.");
        }
    }

    private ConditionnementDto dto(Conditionnement conditionnement) {
        return new ConditionnementDto(
                conditionnement.getId(),
                conditionnement.getVersion(),
                conditionnement.getArticle().getId(),
                conditionnement.getNom(),
                conditionnement.getUniteBase(),
                conditionnement.getQuantiteParConditionnement(),
                conditionnement.isActif());
    }

    private void auditer(String auteur, String action, Conditionnement conditionnement) {
        audit.save(new JournalAudit(
                auteur,
                action,
                "Conditionnement",
                conditionnement.getId().toString(),
                conditionnement.getNom()));
    }

    private ResponseStatusException erreur(HttpStatus statut, String message) {
        return new ResponseStatusException(statut, message);
    }
}