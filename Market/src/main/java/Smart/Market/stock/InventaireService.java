package Smart.Market.stock;

import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventaireService {
    private final ArticleRepository articles;
    private final StockRepository stocks;
    private final StockService stockService;
    private final JournalAuditRepository audit;
    private final EntityManager em;

    public InventaireService(
            ArticleRepository articles,
            StockRepository stocks,
            StockService stockService,
            JournalAuditRepository audit,
            EntityManager em) {
        this.articles = articles;
        this.stocks = stocks;
        this.stockService = stockService;
        this.audit = audit;
        this.em = em;
    }

    public record Cible(UUID articleId, UUID lotId) {}

    public record Creation(UUID cleOperation, List<Cible> lignes) {}

    public record LigneComptee(
            UUID articleId,
            UUID lotId,
            BigDecimal quantite) {}

    public record Comptage(Long version, List<LigneComptee> lignes) {}

    public record VersionDemandee(Long version) {}

    public record LigneDto(
            UUID articleId,
            UUID lotId,
            BigDecimal stockInitial,
            BigDecimal quantiteComptee,
            BigDecimal ecart,
            UUID mouvementId) {}

    public record InventaireDto(
            UUID id,
            long version,
            UUID cleOperation,
            Inventaire.Statut statut,
            String creePar,
            Instant creeLe,
            String terminePar,
            Instant termineLe,
            List<LigneDto> lignes) {}

    public record ResumeInventaire(
            UUID id,
            long version,
            Inventaire.Statut statut,
            String creePar,
            Instant creeLe,
            String terminePar,
            Instant termineLe) {}

    public record PageInventaires(
            List<ResumeInventaire> inventaires,
            int page,
            int taille,
            long total) {}

    @Transactional
    public InventaireDto creer(Creation demande, String auteur) {
        verifierAuteur(auteur);

        if (demande == null || demande.cleOperation() == null) {
            throw new IllegalArgumentException(
                    "La clé d'opération est obligatoire.");
        }

        List<Cible> cibles = normaliser(demande.lignes());
        Inventaire precedent = trouverParCle(demande.cleOperation());

        if (precedent != null) {
            return verifierRepetition(precedent, cibles, auteur);
        }

        Map<UUID, Article> verrouilles = verrouillerArticles(cibles);
        precedent = trouverParCle(demande.cleOperation());

        if (precedent != null) {
            return verifierRepetition(precedent, cibles, auteur);
        }

        Inventaire inventaire = new Inventaire(demande.cleOperation(), auteur);

        for (Cible cible : cibles) {
            Article article = verrouilles.get(cible.articleId());

            if (!article.isActif()) {
                throw new IllegalArgumentException("Un article est désactivé.");
            }

            verifierLot(cible);
            inventaire.lignes.add(new Inventaire.Ligne(
                    cible.articleId(),
                    cible.lotId(),
                    solde(cible),
                    nombreMouvements(cible)));
        }

        em.persist(inventaire);
        em.flush();
        journaliser(auteur, "CREATION_INVENTAIRE", inventaire);
        return dto(inventaire);
    }

    @Transactional
    public InventaireDto compter(UUID id, Comptage demande, String auteur) {
        verifierAuteur(auteur);

        if (demande == null || demande.lignes() == null) {
            throw new IllegalArgumentException("Le comptage est obligatoire.");
        }

        Inventaire inventaire = verrouiller(id);
        verifierBrouillonEtVersion(inventaire, demande.version());

        if (demande.lignes().size() != inventaire.lignes.size()) {
            throw new IllegalArgumentException(
                    "Toutes les lignes doivent être comptées.");
        }

        Map<Cible, BigDecimal> quantites = new HashMap<>();

        for (LigneComptee ligne : demande.lignes()) {
            if (ligne == null || ligne.articleId() == null) {
                throw new IllegalArgumentException(
                        "Une ligne du comptage est invalide.");
            }

            Cible cible = new Cible(ligne.articleId(), ligne.lotId());

            if (quantites.putIfAbsent(cible, quantite(ligne.quantite())) != null) {
                throw new IllegalArgumentException(
                        "Une ligne du comptage est répétée.");
            }
        }

        for (Inventaire.Ligne ligne : inventaire.lignes) {
            Cible cible = new Cible(ligne.articleId, ligne.lotId);

            if (!quantites.containsKey(cible)) {
                throw new IllegalArgumentException(
                        "Le comptage ne correspond pas à l'inventaire.");
            }

            ligne.quantiteComptee = quantites.get(cible);
        }

        em.flush();
        journaliser(auteur, "COMPTAGE_INVENTAIRE", inventaire);
        return dto(inventaire);
    }

    @Transactional
    public InventaireDto valider(
            UUID id,
            VersionDemandee demande,
            String auteur) {
        verifierAuteur(auteur);
        Inventaire inventaire = verrouiller(id);

        if (inventaire.statut == Inventaire.Statut.VALIDE) {
            return dto(inventaire);
        }

        verifierBrouillonEtVersion(
                inventaire,
                demande == null ? null : demande.version());

        List<Cible> cibles = new ArrayList<>();

        for (Inventaire.Ligne ligne : inventaire.lignes) {
            if (ligne.quantiteComptee == null) {
                throw new IllegalArgumentException(
                        "Toutes les lignes doivent être comptées.");
            }

            cibles.add(new Cible(ligne.articleId, ligne.lotId));
        }

        verrouillerArticles(cibles);

        for (Inventaire.Ligne ligne : inventaire.lignes) {
            Cible cible = new Cible(ligne.articleId, ligne.lotId);

            if (nombreMouvements(cible) != ligne.mouvementsInitiaux
                    || solde(cible).compareTo(ligne.stockInitial) != 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Le stock a changé depuis le début de l'inventaire. "
                                + "Crée un nouvel inventaire.");
            }
        }

        for (Inventaire.Ligne ligne : inventaire.lignes) {
            BigDecimal ecart = ligne.quantiteComptee.subtract(ligne.stockInitial);

            if (ecart.signum() != 0) {
                MouvementStock.Type type = ecart.signum() > 0
                        ? MouvementStock.Type.AJUSTEMENT_POSITIF
                        : MouvementStock.Type.AJUSTEMENT_NEGATIF;

                StockService.MouvementDto mouvement = stockService.enregistrer(
                        new StockService.DemandeMouvement(
                                UUID.randomUUID(),
                                ligne.articleId,
                                ligne.lotId,
                                type,
                                ecart.abs(),
                                "Inventaire " + inventaire.id),
                        auteur);

                ligne.mouvementId = mouvement.id();
            }
        }

        inventaire.statut = Inventaire.Statut.VALIDE;
        inventaire.terminePar = auteur;
        inventaire.termineLe = Instant.now();

        em.flush();
        journaliser(auteur, "VALIDATION_INVENTAIRE", inventaire);
        return dto(inventaire);
    }

    @Transactional
    public InventaireDto annuler(
            UUID id,
            VersionDemandee demande,
            String auteur) {
        verifierAuteur(auteur);
        Inventaire inventaire = verrouiller(id);

        if (inventaire.statut == Inventaire.Statut.ANNULE) {
            return dto(inventaire);
        }

        verifierBrouillonEtVersion(
                inventaire,
                demande == null ? null : demande.version());

        inventaire.statut = Inventaire.Statut.ANNULE;
        inventaire.terminePar = auteur;
        inventaire.termineLe = Instant.now();

        em.flush();
        journaliser(auteur, "ANNULATION_INVENTAIRE", inventaire);
        return dto(inventaire);
    }

    @Transactional(readOnly = true)
    public InventaireDto obtenir(UUID id) {
        Inventaire inventaire = em.find(Inventaire.class, id);

        if (inventaire == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Inventaire introuvable.");
        }

        return dto(inventaire);
    }

    @Transactional(readOnly = true)
    public PageInventaires lister(int page, int taille) {
        if (page < 0
                || taille < 1
                || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Pagination invalide.");
        }

        List<ResumeInventaire> inventaires = em.createQuery(
                        "select i from Inventaire i "
                                + "order by i.creeLe desc, i.id desc",
                        Inventaire.class)
                .setFirstResult(page * taille)
                .setMaxResults(taille)
                .getResultList()
                .stream()
                .map(i -> new ResumeInventaire(
                        i.id,
                        i.version,
                        i.statut,
                        i.creePar,
                        i.creeLe,
                        i.terminePar,
                        i.termineLe))
                .toList();

        long total = em.createQuery(
                        "select count(i) from Inventaire i",
                        Long.class)
                .getSingleResult();

        return new PageInventaires(inventaires, page, taille, total);
    }

    private Inventaire trouverParCle(UUID cle) {
        List<Inventaire> resultats = em.createQuery(
                        "select i from Inventaire i where i.cleOperation = :cle",
                        Inventaire.class)
                .setParameter("cle", cle)
                .setMaxResults(1)
                .getResultList();

        return resultats.isEmpty() ? null : resultats.get(0);
    }

    private InventaireDto verifierRepetition(
            Inventaire inventaire,
            List<Cible> cibles,
            String auteur) {
        if (!inventaire.creePar.equals(auteur)
                || inventaire.lignes.size() != cibles.size()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette clé correspond à un autre inventaire.");
        }

        for (int i = 0; i < cibles.size(); i++) {
            Inventaire.Ligne ligne = inventaire.lignes.get(i);
            Cible cible = cibles.get(i);

            if (!ligne.articleId.equals(cible.articleId())
                    || !Objects.equals(ligne.lotId, cible.lotId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cette clé correspond à un autre inventaire.");
            }
        }

        return dto(inventaire);
    }

    private List<Cible> normaliser(List<Cible> lignes) {
        if (lignes == null || lignes.isEmpty() || lignes.size() > 200) {
            throw new IllegalArgumentException(
                    "L'inventaire doit contenir entre 1 et 200 lignes.");
        }

        Set<Cible> uniques = new HashSet<>();

        for (Cible cible : lignes) {
            if (cible == null
                    || cible.articleId() == null
                    || !uniques.add(cible)) {
                throw new IllegalArgumentException(
                        "Une ligne est invalide ou répétée.");
            }
        }

        List<Cible> resultat = new ArrayList<>(lignes);
        resultat.sort(Comparator.comparing(Cible::articleId)
                .thenComparing(
                        Cible::lotId,
                        Comparator.nullsFirst(Comparator.naturalOrder())));

        return resultat;
    }

    private Map<UUID, Article> verrouillerArticles(List<Cible> cibles) {
        Map<UUID, Article> resultat = new HashMap<>();
        List<UUID> ids = cibles.stream()
                .map(Cible::articleId)
                .distinct()
                .sorted()
                .toList();

        for (UUID id : ids) {
            Article article = articles.verrouillerParId(id)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Article introuvable."));
            resultat.put(id, article);
        }

        return resultat;
    }

    private void verifierLot(Cible cible) {
        if (cible.lotId() != null) {
            Lot lot = em.find(Lot.class, cible.lotId());

            if (lot == null
                    || !lot.getArticle().getId().equals(cible.articleId())) {
                throw new IllegalArgumentException(
                        "Le lot est introuvable ou ne correspond pas à l'article.");
            }
        }
    }

    private BigDecimal solde(Cible cible) {
        BigDecimal valeur = cible.lotId() == null
                ? stocks.soldeSansLot(cible.articleId())
                : stocks.soldeLot(cible.lotId());

        if (valeur == null) {
            throw new IllegalStateException("Le solde de stock est indisponible.");
        }

        try {
            BigDecimal resultat = valeur.setScale(
                    3,
                    RoundingMode.UNNECESSARY);

            if (resultat.precision() > 19) {
                throw new IllegalArgumentException("Le solde est trop élevé.");
            }

            return resultat;
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "Le solde contient trop de décimales.",
                    exception);
        }
    }

    private long nombreMouvements(Cible cible) {
        String hql = "select count(m) from MouvementStock m "
                + "where m.article.id = :articleId "
                + (cible.lotId() == null
                        ? "and m.lot is null"
                        : "and m.lot.id = :lotId");

        var requete = em.createQuery(hql, Long.class)
                .setParameter("articleId", cible.articleId());

        if (cible.lotId() != null) {
            requete.setParameter("lotId", cible.lotId());
        }

        return requete.getSingleResult();
    }

    private BigDecimal quantite(BigDecimal valeur) {
        if (valeur == null || valeur.signum() < 0) {
            throw new IllegalArgumentException(
                    "La quantité comptée doit être positive ou nulle.");
        }

        try {
            BigDecimal resultat = valeur.setScale(
                    3,
                    RoundingMode.UNNECESSARY);

            if (resultat.precision() > 19) {
                throw new IllegalArgumentException(
                        "La quantité comptée est trop élevée.");
            }

            return resultat;
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "Trois décimales au maximum sont autorisées.",
                    exception);
        }
    }

    private Inventaire verrouiller(UUID id) {
        Inventaire inventaire = em.find(
                Inventaire.class,
                id,
                LockModeType.PESSIMISTIC_WRITE);

        if (inventaire == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Inventaire introuvable.");
        }

        return inventaire;
    }

    private void verifierBrouillonEtVersion(
            Inventaire inventaire,
            Long version) {
        if (inventaire.statut != Inventaire.Statut.BROUILLON) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "L'inventaire n'est plus un brouillon.");
        }

        if (version == null || version.longValue() != inventaire.version) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "L'inventaire a changé. Recharge-le.");
        }
    }

    private void verifierAuteur(String auteur) {
        if (auteur == null || auteur.isBlank() || auteur.length() > 150) {
            throw new IllegalArgumentException("Auteur invalide.");
        }
    }

    private void journaliser(
            String auteur,
            String action,
            Inventaire inventaire) {
        audit.save(new JournalAudit(
                auteur,
                action,
                "Inventaire",
                inventaire.id.toString(),
                inventaire.lignes.size() + " ligne(s)"));
    }

    private InventaireDto dto(Inventaire inventaire) {
        List<LigneDto> lignes = inventaire.lignes.stream()
                .map(ligne -> new LigneDto(
                        ligne.articleId,
                        ligne.lotId,
                        ligne.stockInitial,
                        ligne.quantiteComptee,
                        ligne.quantiteComptee == null
                                ? null
                                : ligne.quantiteComptee.subtract(ligne.stockInitial),
                        ligne.mouvementId))
                .toList();

        return new InventaireDto(
                inventaire.id,
                inventaire.version,
                inventaire.cleOperation,
                inventaire.statut,
                inventaire.creePar,
                inventaire.creeLe,
                inventaire.terminePar,
                inventaire.termineLe,
                lignes);
    }
}