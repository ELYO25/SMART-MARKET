package Smart.Market.vente;

import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import Smart.Market.stock.Lot;
import Smart.Market.stock.MouvementStock;
import Smart.Market.stock.StockRepository;
import Smart.Market.stock.StockService;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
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
public class VenteService {
    private final ArticleRepository articles;
    private final StockRepository stocks;
    private final StockService stockService;
    private final JournalAuditRepository audit;
    private final EntityManager em;

    public VenteService(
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

    public record LigneDemandee(
            UUID articleId,
            BigDecimal quantite,
            BigDecimal prixUnitaire) {
    }

    public record Demande(
            UUID cleOperation,
            BigDecimal montantRecu,
            List<LigneDemandee> lignes,
            BigDecimal montantRemise,
            String motifRemise) {
        public Demande(UUID cleOperation, BigDecimal montantRecu, List<LigneDemandee> lignes) {
            this(cleOperation, montantRecu, lignes, null, null);
        }
    }

    public record LigneDto(
            UUID articleId,
            String reference,
            String designation,
            String unite,
            BigDecimal quantite,
            BigDecimal prixUnitaire,
            BigDecimal sousTotal) {
    }

    public record SortieDto(
            UUID articleId,
            UUID lotId,
            BigDecimal quantite,
            UUID mouvementId) {
    }

    public record VenteDto(
            UUID id,
            UUID cleOperation,
            String reference,
            String creePar,
            Instant creeLe,
            BigDecimal total,
            String moyenPaiement,
            BigDecimal montantRecu,
            BigDecimal monnaieRendue,
            List<LigneDto> lignes,
            List<SortieDto> sorties,
            BigDecimal montantRemise,
            String motifRemise) {
        public VenteDto(UUID id, UUID cleOperation, String reference, String creePar,
                        Instant creeLe, BigDecimal total, String moyenPaiement,
                        BigDecimal montantRecu, BigDecimal monnaieRendue,
                        List<LigneDto> lignes, List<SortieDto> sorties) {
            this(id, cleOperation, reference, creePar, creeLe, total, moyenPaiement,
                    montantRecu, monnaieRendue, lignes, sorties, BigDecimal.ZERO.setScale(2), null);
        }
    }

    public record ResumeVente(
            UUID id,
            String reference,
            String creePar,
            Instant creeLe,
            BigDecimal total) {
    }

    public record PageVentes(
            List<ResumeVente> ventes,
            int page,
            int taille,
            long total) {
    }

    private record LigneValidee(
            UUID articleId,
            BigDecimal quantite,
            BigDecimal prix,
            BigDecimal sousTotal) {
    }

    private record SortiePlanifiee(
            UUID articleId,
            UUID lotId,
            BigDecimal quantite) {
    }

    @Transactional
    public VenteDto creer(Demande demande, String auteur) {
        String auteurValide = verifierAuteur(auteur);

        if (demande == null || demande.cleOperation() == null) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "La clé d'opération est obligatoire.");
        }

        List<LigneValidee> lignes = verifierLignes(demande.lignes());
        BigDecimal recu = decimal(
                demande.montantRecu(),
                "Le montant reçu",
                2,
                false);

        BigDecimal sousTotal = lignes.stream()
                .map(LigneValidee::sousTotal)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);

        if (sousTotal.precision() > 19) {
            throw erreur(HttpStatus.BAD_REQUEST, "Le total est trop élevé.");
        }

        BigDecimal remise = demande.montantRemise() == null
                ? BigDecimal.ZERO.setScale(2)
                : decimal(demande.montantRemise(), "La remise", 2, false);
        String motifRemise = demande.motifRemise() == null ? null : demande.motifRemise().trim();
        if (remise.compareTo(sousTotal) > 0) {
            throw erreur(HttpStatus.BAD_REQUEST, "La remise dépasse le sous-total.");
        }
        if (remise.signum() > 0 && (motifRemise == null || motifRemise.isBlank()
                || motifRemise.length() > 500)) {
            throw erreur(HttpStatus.BAD_REQUEST, "Le motif de remise est obligatoire (500 caractères maximum).");
        }
        if (remise.signum() == 0) {
            if (motifRemise != null && !motifRemise.isBlank()) {
                throw erreur(HttpStatus.BAD_REQUEST, "Un motif exige une remise supérieure à zéro.");
            }
            motifRemise = null;
        }
        BigDecimal total = sousTotal.subtract(remise);

        if (recu.compareTo(total) < 0) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Le montant reçu est inférieur au total.");
        }

        Vente precedente = trouverParCle(demande.cleOperation());

        if (precedente != null) {
            return verifierRepetition(precedente, lignes, recu, remise, motifRemise, auteurValide);
        }

        Map<UUID, Article> verrouilles = verrouillerArticles(lignes);
        precedente = trouverParCle(demande.cleOperation());

        if (precedente != null) {
            return verifierRepetition(precedente, lignes, recu, remise, motifRemise, auteurValide);
        }

        List<SortiePlanifiee> sorties = new ArrayList<>();
        LocalDate aujourdhui = LocalDate.now(PromotionService.FUSEAU);

        for (LigneValidee ligne : lignes) {
            Article article = verrouilles.get(ligne.articleId());

            if (!article.isActif()) {
                throw erreur(HttpStatus.CONFLICT, "Un article est désactivé.");
            }

            Promotion promotion = PromotionService.active(em, article.getId(), aujourdhui);
            BigDecimal prixApplicable = promotion == null
                    ? article.getPrixVente() : article.getPrixVente().min(promotion.prixPromotionnel);
            if (prixApplicable.compareTo(ligne.prix()) != 0) {
                throw erreur(
                        HttpStatus.CONFLICT,
                        "Le prix d'un article a changé. Recharge le panier.");
            }

            planifierSorties(
                    article.getId(),
                    ligne.quantite(),
                    aujourdhui,
                    sorties);
        }

        Vente vente = new Vente(
                demande.cleOperation(),
                auteurValide,
                total,
                recu);
        vente.montantRemise = remise;
        vente.motifRemise = motifRemise;

        List<BigDecimal> remises = repartirRemise(
                lignes.stream().map(LigneValidee::sousTotal).toList(), remise);
        for (int i = 0; i < lignes.size(); i++) {
            LigneValidee ligne = lignes.get(i);
            Article article = verrouilles.get(ligne.articleId());

            Vente.Ligne ligneVente = new Vente.Ligne(
                    article.getId(),
                    article.getReference(),
                    article.getDesignation(),
                    article.getUnite(),
                    ligne.quantite(),
                    ligne.prix(),
                    ligne.sousTotal());
            ligneVente.remiseLigne = remises.get(i);
            vente.lignes.add(ligneVente);
        }

        em.persist(vente);
        em.flush();

        for (SortiePlanifiee sortie : sorties) {
            StockService.MouvementDto mouvement = stockService.enregistrer(
                    new StockService.DemandeMouvement(
                            UUID.randomUUID(),
                            sortie.articleId(),
                            sortie.lotId(),
                            MouvementStock.Type.AJUSTEMENT_NEGATIF,
                            sortie.quantite(),
                            "Vente " + vente.reference),
                    auteurValide);

            vente.sorties.add(new Vente.Sortie(
                    sortie.articleId(),
                    sortie.lotId(),
                    sortie.quantite(),
                    mouvement.id()));
        }

        em.flush();

        audit.save(new JournalAudit(
                auteurValide,
                "VENTE",
                "Vente",
                vente.id.toString(),
                vente.reference));

        if (remise.signum() > 0) {
            audit.save(new JournalAudit(auteurValide, "REMISE_VENTE", "Vente",
                    vente.id.toString(), "Remise : " + remise.toPlainString() + " Ar ; motif : " + motifRemise));
        }

        return dto(vente);
    }

    static List<BigDecimal> repartirRemise(List<BigDecimal> sousTotaux, BigDecimal remise) {
        BigInteger totalCentimes = sousTotaux.stream()
                .map(valeur -> valeur.movePointRight(2).toBigIntegerExact())
                .reduce(BigInteger.ZERO, BigInteger::add);
        BigInteger remiseCentimes = remise.movePointRight(2).toBigIntegerExact();
        List<BigInteger> parts = new ArrayList<>();
        List<BigInteger> restes = new ArrayList<>();
        BigInteger alloue = BigInteger.ZERO;
        for (BigDecimal sousTotal : sousTotaux) {
            BigInteger[] division = totalCentimes.signum() == 0
                    ? new BigInteger[]{BigInteger.ZERO, BigInteger.ZERO}
                    : sousTotal.movePointRight(2).toBigIntegerExact()
                            .multiply(remiseCentimes).divideAndRemainder(totalCentimes);
            parts.add(division[0]);
            restes.add(division[1]);
            alloue = alloue.add(division[0]);
        }
        int restant = remiseCentimes.subtract(alloue).intValueExact();
        List<Integer> ordre = new ArrayList<>();
        for (int i = 0; i < sousTotaux.size(); i++) {
            ordre.add(i);
        }
        ordre.sort(Comparator.<Integer, BigInteger>comparing(restes::get).reversed()
                .thenComparingInt(Integer::intValue));
        for (int i = 0; i < restant; i++) {
            int index = ordre.get(i);
            parts.set(index, parts.get(index).add(BigInteger.ONE));
        }
        return parts.stream().map(centimes -> new BigDecimal(centimes, 2)).toList();
    }

    @Transactional(readOnly = true)
    public VenteDto obtenir(UUID id) {
        Vente vente = em.find(Vente.class, id);

        if (vente == null) {
            throw erreur(HttpStatus.NOT_FOUND, "Vente introuvable.");
        }

        return dto(vente);
    }

    @Transactional(readOnly = true)
    public PageVentes lister(int page, int taille) {
        if (page < 0
                || taille < 1
                || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw erreur(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        List<ResumeVente> ventes = em.createQuery(
                        "select v from Vente v "
                                + "order by v.creeLe desc, v.id desc",
                        Vente.class)
                .setFirstResult(page * taille)
                .setMaxResults(taille)
                .getResultList()
                .stream()
                .map(v -> new ResumeVente(
                        v.id,
                        v.reference,
                        v.creePar,
                        v.creeLe,
                        v.total))
                .toList();

        long total = em.createQuery(
                        "select count(v) from Vente v",
                        Long.class)
                .getSingleResult();

        return new PageVentes(ventes, page, taille, total);
    }

    private List<LigneValidee> verifierLignes(
            List<LigneDemandee> demandes) {
        if (demandes == null || demandes.isEmpty() || demandes.size() > 100) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "La vente doit contenir entre 1 et 100 lignes.");
        }

        List<LigneValidee> resultat = new ArrayList<>();
        Set<UUID> uniques = new HashSet<>();

        for (LigneDemandee ligne : demandes) {
            if (ligne == null
                    || ligne.articleId() == null
                    || !uniques.add(ligne.articleId())) {
                throw erreur(
                        HttpStatus.BAD_REQUEST,
                        "Un article est absent ou répété. Regroupe ses quantités.");
            }

            BigDecimal quantite = decimal(
                    ligne.quantite(),
                    "La quantité",
                    3,
                    true);

            BigDecimal prix = decimal(
                    ligne.prixUnitaire(),
                    "Le prix unitaire",
                    2,
                    false);

            BigDecimal sousTotal = quantite.multiply(prix)
                    .setScale(2, RoundingMode.HALF_UP);

            if (sousTotal.precision() > 19) {
                throw erreur(HttpStatus.BAD_REQUEST, "Le sous-total est trop élevé.");
            }

            resultat.add(new LigneValidee(
                    ligne.articleId(),
                    quantite,
                    prix,
                    sousTotal));
        }

        return resultat;
    }

    private BigDecimal decimal(
            BigDecimal valeur,
            String nom,
            int decimales,
            boolean strictementPositif) {
        if (valeur == null
                || valeur.signum() < 0
                || (strictementPositif && valeur.signum() == 0)) {
            throw erreur(HttpStatus.BAD_REQUEST, nom + " est invalide.");
        }

        try {
            BigDecimal resultat = valeur.setScale(
                    decimales,
                    RoundingMode.UNNECESSARY);

            if (resultat.precision() > 19) {
                throw erreur(HttpStatus.BAD_REQUEST, nom + " est trop élevé.");
            }

            return resultat;
        } catch (ArithmeticException exception) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    nom + " dépasse le nombre de décimales autorisé.");
        }
    }

    private Map<UUID, Article> verrouillerArticles(
            List<LigneValidee> lignes) {
        Map<UUID, Article> resultat = new HashMap<>();

        for (UUID id : lignes.stream()
                .map(LigneValidee::articleId)
                .distinct()
                .sorted()
                .toList()) {
            Article article = articles.verrouillerParId(id)
                    .orElseThrow(() -> erreur(
                            HttpStatus.NOT_FOUND,
                            "Article introuvable."));

            resultat.put(id, article);
        }

        return resultat;
    }

    private void planifierSorties(
            UUID articleId,
            BigDecimal quantite,
            LocalDate aujourdhui,
            List<SortiePlanifiee> sorties) {
        List<Lot> lots = em.createQuery(
                        "select l from Lot l where l.article.id = :articleId "
                                + "and (l.dateLimite is null "
                                + "or l.dateLimite >= :aujourdhui) "
                                + "order by case when l.dateLimite is null "
                                + "then 1 else 0 end, l.dateLimite, l.id",
                        Lot.class)
                .setParameter("articleId", articleId)
                .setParameter("aujourdhui", aujourdhui)
                .getResultList();

        BigDecimal restant = quantite;

        for (Lot lot : lots) {
            BigDecimal disponible = verifierSolde(stocks.soldeLot(lot.getId()));
            BigDecimal pris = restant.min(disponible);

            if (pris.signum() > 0) {
                sorties.add(new SortiePlanifiee(
                        articleId,
                        lot.getId(),
                        pris));
                restant = restant.subtract(pris);
            }

            if (restant.signum() == 0) {
                return;
            }
        }

        BigDecimal sansLot = verifierSolde(stocks.soldeSansLot(articleId));
        BigDecimal pris = restant.min(sansLot);

        if (pris.signum() > 0) {
            sorties.add(new SortiePlanifiee(articleId, null, pris));
            restant = restant.subtract(pris);
        }

        if (restant.signum() > 0) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "Stock vendable insuffisant ; les lots périmés sont exclus.");
        }
    }

    private BigDecimal verifierSolde(BigDecimal solde) {
        if (solde == null) {
            throw new IllegalStateException("Solde de stock indisponible.");
        }

        if (solde.signum() < 0) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "Un solde de stock est négatif. Corrige-le avant la vente.");
        }

        return solde;
    }

    private Vente trouverParCle(UUID cle) {
        List<Vente> resultats = em.createQuery(
                        "select v from Vente v where v.cleOperation = :cle",
                        Vente.class)
                .setParameter("cle", cle)
                .setMaxResults(1)
                .getResultList();

        return resultats.isEmpty() ? null : resultats.get(0);
    }

    private VenteDto verifierRepetition(
            Vente vente,
            List<LigneValidee> lignes,
            BigDecimal recu,
            BigDecimal remise,
            String motifRemise,
            String auteur) {
        if (!vente.creePar.equals(auteur)
                || vente.montantRecu.compareTo(recu) != 0
                || (vente.montantRemise == null ? BigDecimal.ZERO : vente.montantRemise)
                        .compareTo(remise) != 0
                || !Objects.equals(vente.motifRemise, motifRemise)
                || vente.lignes.size() != lignes.size()) {
            throw erreur(
                    HttpStatus.CONFLICT,
                    "Cette clé correspond à une autre vente.");
        }

        for (int i = 0; i < lignes.size(); i++) {
            Vente.Ligne ancienne = vente.lignes.get(i);
            LigneValidee nouvelle = lignes.get(i);

            if (!Objects.equals(ancienne.articleId, nouvelle.articleId())
                    || ancienne.quantite.compareTo(nouvelle.quantite()) != 0
                    || ancienne.prixUnitaire.compareTo(nouvelle.prix()) != 0) {
                throw erreur(
                        HttpStatus.CONFLICT,
                        "Cette clé correspond à une autre vente.");
            }
        }

        return dto(vente);
    }

    private String verifierAuteur(String auteur) {
        if (auteur == null
                || auteur.isBlank()
                || auteur.trim().length() > 150) {
            throw erreur(HttpStatus.BAD_REQUEST, "Auteur invalide.");
        }

        return auteur.trim();
    }

    private ResponseStatusException erreur(HttpStatus statut, String detail) {
        return new ResponseStatusException(statut, detail);
    }

    private VenteDto dto(Vente vente) {
        List<LigneDto> lignes = vente.lignes.stream()
                .map(ligne -> new LigneDto(
                        ligne.articleId,
                        ligne.reference,
                        ligne.designation,
                        ligne.unite,
                        ligne.quantite,
                        ligne.prixUnitaire,
                        ligne.sousTotal))
                .toList();

        List<SortieDto> sorties = vente.sorties.stream()
                .map(sortie -> new SortieDto(
                        sortie.articleId,
                        sortie.lotId,
                        sortie.quantite,
                        sortie.mouvementId))
                .toList();

        return new VenteDto(
                vente.id,
                vente.cleOperation,
                vente.reference,
                vente.creePar,
                vente.creeLe,
                vente.total,
                vente.moyenPaiement,
                vente.montantRecu,
                vente.monnaieRendue,
                lignes,
                sorties,
                vente.montantRemise == null ? BigDecimal.ZERO.setScale(2) : vente.montantRemise,
                vente.motifRemise);
    }
}