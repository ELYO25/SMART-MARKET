package Smart.Market.catalogue;

import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogueService {

    private final ArticleRepository articleRepository;
    private final EntityManager entityManager;

    public CatalogueService(
            ArticleRepository articleRepository,
            EntityManager entityManager) {
        this.articleRepository = articleRepository;
        this.entityManager = entityManager;
    }

    public record DemandeCategorie(String nom) {
    }

    public record CategorieDto(UUID id, String nom, boolean actif) {
    }

    public record DemandeArticle(
            String reference,
            String designation,
            String unite,
            BigDecimal prixVente,
            BigDecimal coutAchat,
            UUID categorieId,
            List<String> codesBarres,
            Boolean actif,
            Long version) {
    }

    public record ArticleDto(
            UUID id,
            long version,
            String reference,
            String designation,
            String unite,
            BigDecimal prixVente,
            BigDecimal coutAchat,
            UUID categorieId,
            String categorie,
            List<String> codesBarres,
            boolean actif) {
    }

    public record PageArticles(
            List<ArticleDto> articles,
            int page,
            int taille,
            long total) {
    }

    public record HistoriquePrixDto(
            UUID id,
            BigDecimal prixVente,
            BigDecimal coutAchat,
            Instant modifieLe,
            String auteur) {
    }

    @Transactional(readOnly = true)
    public List<HistoriquePrixDto> historiquePrix(UUID articleId) {
        trouverArticle(articleId);

        return entityManager.createQuery(
                        "select h from HistoriquePrix h "
                                + "where h.article.id = :articleId "
                                + "order by h.modifieLe desc",
                        HistoriquePrix.class)
                .setParameter("articleId", articleId)
                .setMaxResults(100)
                .getResultList()
                .stream()
                .map(historique -> new HistoriquePrixDto(
                        historique.getId(),
                        historique.getPrixVente(),
                        historique.getCoutAchat(),
                        historique.getModifieLe(),
                        historique.getAuteur()))
                .toList();
    }

    private void memoriserPrix(Article article, String acteur) {
        if (acteur == null || acteur.isBlank()) {
            throw new IllegalStateException("L'auteur de la modification est obligatoire.");
        }

        entityManager.persist(new HistoriquePrix(article, acteur));
    }
    
    @Transactional
    public CategorieDto creerCategorie(DemandeCategorie demande) {
        Categorie categorie = new Categorie(demande.nom());
        entityManager.persist(categorie);
        entityManager.flush();
        return categorieDto(categorie);
    }

    @Transactional(readOnly = true)
    public List<CategorieDto> listerCategories() {
        return entityManager.createQuery(
                        "select c from Categorie c order by c.nom", Categorie.class)
                .getResultList()
                .stream()
                .map(this::categorieDto)
                .toList();
    }

    @Transactional
    public ArticleDto creerArticle(DemandeArticle demande, String acteur) {
        DonneesArticle donnees = verifier(demande);

        if (articleRepository.findByReference(donnees.reference()).isPresent()) {
            throw new IllegalArgumentException("Cette référence existe déjà.");
        }

        Article article = new Article(
                donnees.reference(),
                donnees.designation(),
                donnees.unite(),
                donnees.prixVente(),
                donnees.coutAchat(),
                donnees.categorie(),
                donnees.codesBarres());

        articleRepository.save(article);
        entityManager.flush();
        memoriserPrix(article, acteur);
        return articleDto(article);
    }

    @Transactional
    public ArticleDto modifierArticle(UUID id, DemandeArticle demande, String acteur) {
        Article article = trouverArticle(id);

        if (demande.version() == null
                || demande.version().longValue() != article.getVersion()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "L'article a changé. Recharge les données avant de recommencer.");
        }

        if (demande.actif() == null) {
            throw new IllegalArgumentException("Le statut actif est obligatoire.");
        }

        DonneesArticle donnees = verifier(demande);

        articleRepository.findByReference(donnees.reference())
                .filter(autre -> !autre.getId().equals(id))
                .ifPresent(autre -> {
                    throw new IllegalArgumentException("Cette référence existe déjà.");
                });

        boolean prixModifie =
                article.getPrixVente().compareTo(donnees.prixVente()) != 0
                || article.getCoutAchat().compareTo(donnees.coutAchat()) != 0;
        article.appliquer(
                donnees.reference(),
                donnees.designation(),
                donnees.unite(),
                donnees.prixVente(),
                donnees.coutAchat(),
                donnees.categorie(),
                donnees.codesBarres(),
                demande.actif());

        entityManager.flush();
        if (prixModifie) {
            memoriserPrix(article, acteur);
        }
        return articleDto(article);
    }

    @Transactional(readOnly = true)
    public ArticleDto obtenirArticle(UUID id) {
        return articleDto(trouverArticle(id));
    }

    @Transactional(readOnly = true)
    public ArticleDto obtenirParCodeBarres(String code) {
        String codeNettoye = texte(code, "Le code-barres", 128);

        Article article = articleRepository.trouverParCodeBarres(codeNettoye)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Code-barres introuvable."));

        return articleDto(article);
    }

    @Transactional(readOnly = true)
    public PageArticles listerArticles(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100) {
            throw new IllegalArgumentException(
                    "La page doit être positive et la taille comprise entre 1 et 100.");
        }

        Page<Article> resultat = articleRepository.findAll(PageRequest.of(page, taille));

        return new PageArticles(
                resultat.getContent().stream().map(this::articleDto).toList(),
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    private Article trouverArticle(UUID id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article introuvable."));
    }

    private DonneesArticle verifier(DemandeArticle demande) {
        String reference = texte(demande.reference(), "La référence", 100)
                .toUpperCase(Locale.ROOT);
        String designation = texte(demande.designation(), "La désignation", 200);
        String unite = texte(demande.unite(), "L'unité", 50);

        BigDecimal prixVente = montant(demande.prixVente(), "Le prix de vente");
        BigDecimal coutAchat = montant(demande.coutAchat(), "Le coût d'achat");

        if (demande.categorieId() == null) {
            throw new IllegalArgumentException("La catégorie est obligatoire.");
        }

        Categorie categorie = entityManager.find(Categorie.class, demande.categorieId());

        if (categorie == null || !categorie.isActif()) {
            throw new IllegalArgumentException("La catégorie est introuvable ou inactive.");
        }

        if (demande.codesBarres() == null) {
            throw new IllegalArgumentException(
                    "La liste des codes-barres est obligatoire ; utilise [] si elle est vide.");
        }

        Set<String> codes = new HashSet<>();
        for (String code : demande.codesBarres()) {
            String codeNettoye = texte(code, "Le code-barres", 128);
            if (!codes.add(codeNettoye)) {
                throw new IllegalArgumentException("Un code-barres est présent plusieurs fois.");
            }
        }

        return new DonneesArticle(
                reference, designation, unite, prixVente, coutAchat, categorie, codes);
    }

    private String texte(String valeur, String nom, int longueurMaximale) {
        if (valeur == null || valeur.isBlank()
                || valeur.trim().length() > longueurMaximale) {
            throw new IllegalArgumentException(
                    nom + " doit contenir entre 1 et " + longueurMaximale + " caractères.");
        }
        return valeur.trim();
    }

    private BigDecimal montant(BigDecimal valeur, String nom) {
        if (valeur == null || valeur.signum() < 0) {
            throw new IllegalArgumentException(nom + " doit être positif ou nul.");
        }

        try {
            BigDecimal resultat = valeur.setScale(2, RoundingMode.UNNECESSARY);

            if (resultat.precision() > 19) {
                throw new IllegalArgumentException(nom + " est trop élevé.");
            }

            return resultat;
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    nom + " ne peut pas avoir plus de deux décimales.", exception);
        }
    }

    private CategorieDto categorieDto(Categorie categorie) {
        return new CategorieDto(categorie.getId(), categorie.getNom(), categorie.isActif());
    }

    private ArticleDto articleDto(Article article) {
        return new ArticleDto(
                article.getId(),
                article.getVersion(),
                article.getReference(),
                article.getDesignation(),
                article.getUnite(),
                article.getPrixVente(),
                article.getCoutAchat(),
                article.getCategorie().getId(),
                article.getCategorie().getNom(),
                article.getCodesBarres().stream().sorted().toList(),
                article.isActif());
    }

    private record DonneesArticle(
            String reference,
            String designation,
            String unite,
            BigDecimal prixVente,
            BigDecimal coutAchat,
            Categorie categorie,
            Set<String> codesBarres) {
    }
}