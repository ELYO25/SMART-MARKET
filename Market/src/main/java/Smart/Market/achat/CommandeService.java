package Smart.Market.achat;

import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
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
public class CommandeService {

    private final CommandeRepository commandeRepository;
    private final FournisseurRepository fournisseurRepository;
    private final ArticleRepository articleRepository;
    private final JournalAuditRepository journalAuditRepository;
    private final EntityManager entityManager;

    public CommandeService(
            CommandeRepository commandeRepository,
            FournisseurRepository fournisseurRepository,
            ArticleRepository articleRepository,
            JournalAuditRepository journalAuditRepository,
            EntityManager entityManager) {
        this.commandeRepository = commandeRepository;
        this.fournisseurRepository = fournisseurRepository;
        this.articleRepository = articleRepository;
        this.journalAuditRepository = journalAuditRepository;
        this.entityManager = entityManager;
    }

    public record DemandeLigne(
            UUID articleId,
            String conditionnement,
            BigDecimal quantite,
            BigDecimal quantiteParConditionnement,
            BigDecimal prixUnitaire) {
    }

    public record CreationCommande(
            UUID cleOperation,
            UUID fournisseurId,
            String remarque,
            List<DemandeLigne> lignes) {
    }

    public record ModificationCommande(
            UUID fournisseurId,
            String remarque,
            List<DemandeLigne> lignes,
            Long version) {
    }

    public record ApprobationCommande(Long version) {
    }

    public record LigneDto(
            UUID id,
            UUID articleId,
            String reference,
            String designation,
            String uniteBase,
            String conditionnement,
            BigDecimal quantite,
            BigDecimal quantiteParConditionnement,
            BigDecimal quantiteBase,
            BigDecimal prixUnitaire,
            BigDecimal sousTotal) {
    }

    public record CommandeDto(
            UUID id,
            long version,
            UUID cleOperation,
            String reference,
            UUID fournisseurId,
            String fournisseur,
            BigDecimal minimumCommande,
            boolean sousMinimumCommande,
            Commande.Statut statut,
            BigDecimal total,
            String remarque,
            Instant creeLe,
            String creePar,
            Instant approuveLe,
            String approuvePar,
            List<LigneDto> lignes) {
    }

    public record ResumeCommande(
            UUID id,
            long version,
            String reference,
            String fournisseur,
            Commande.Statut statut,
            BigDecimal total,
            Instant creeLe) {
    }

    public record PageCommandes(
            List<ResumeCommande> commandes,
            int page,
            int taille,
            long total) {
    }

    @Transactional
    public CommandeDto creer(CreationCommande demande, String auteur) {
        if (demande == null || demande.cleOperation() == null
                || demande.fournisseurId() == null) {
            throw new IllegalArgumentException(
                    "La clé d'opération et le fournisseur sont obligatoires.");
        }

        String remarque = remarque(demande.remarque());
        List<LigneCalculee> lignes = calculerLignes(demande.lignes());

        var precedent = commandeRepository.findByCleOperation(demande.cleOperation());

        if (precedent.isPresent()) {
            Commande commande = precedent.get();

            if (!memeCreation(
                    commande, demande.fournisseurId(), remarque, lignes, auteur)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cette clé correspond déjà à une autre commande ou à une commande modifiée.");
            }

            return dto(commande);
        }

        Fournisseur fournisseur = fournisseurActif(demande.fournisseurId());
        List<LigneCommande> nouvellesLignes = construireLignes(lignes);

        Commande commande = new Commande(
                demande.cleOperation(),
                fournisseur,
                remarque,
                nouvellesLignes,
                total(lignes),
                auteur);

        commandeRepository.save(commande);
        entityManager.flush();

        audit(auteur, "CREATION_COMMANDE", commande);
        return dto(commande);
    }

    @Transactional
    public CommandeDto modifier(
            UUID id,
            ModificationCommande demande,
            String auteur) {
        if (demande == null || demande.fournisseurId() == null) {
            throw new IllegalArgumentException("Le fournisseur est obligatoire.");
        }

        Commande commande = verrouiller(id);
        verifierBrouillonEtVersion(commande, demande.version());

        String remarque = remarque(demande.remarque());
        List<LigneCalculee> lignes = calculerLignes(demande.lignes());
        Fournisseur fournisseur = fournisseurActif(demande.fournisseurId());

        commande.remplacer(
                fournisseur,
                remarque,
                construireLignes(lignes),
                total(lignes));

        entityManager.flush();
        audit(auteur, "MODIFICATION_COMMANDE", commande);
        return dto(commande);
    }

    @Transactional
    public CommandeDto approuver(
            UUID id,
            ApprobationCommande demande,
            String auteur) {
        if (demande == null) {
            throw new IllegalArgumentException("La version est obligatoire.");
        }

        Commande commande = verrouiller(id);
        verifierBrouillonEtVersion(commande, demande.version());

        if (!commande.getFournisseur().isActif()) {
            throw new IllegalArgumentException("Le fournisseur est désactivé.");
        }

        for (LigneCommande ligne : commande.getLignes()) {
            if (!ligne.getArticle().isActif()) {
                throw new IllegalArgumentException(
                        "La commande contient un article désactivé.");
            }
        }

        commande.approuver(auteur);
        entityManager.flush();

        audit(auteur, "APPROBATION_COMMANDE", commande);
        return dto(commande);
    }

    @Transactional(readOnly = true)
    public CommandeDto obtenir(UUID id) {
        Commande commande = commandeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Commande introuvable."));
        return dto(commande);
    }

    @Transactional(readOnly = true)
    public PageCommandes lister(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Pagination invalide.");
        }

        Page<Commande> resultat = commandeRepository.findAllByOrderByCreeLeDesc(
                PageRequest.of(page, taille));

        return new PageCommandes(
                resultat.getContent().stream().map(this::resume).toList(),
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    private Commande verrouiller(UUID id) {
        return commandeRepository.verrouillerParId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Commande introuvable."));
    }

    private void verifierBrouillonEtVersion(Commande commande, Long version) {
        if (commande.getStatut() != Commande.Statut.BROUILLON) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Seul un brouillon peut être modifié.");
        }

        if (version == null || version.longValue() != commande.getVersion()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La commande a changé. Recharge-la.");
        }
    }

    private Fournisseur fournisseurActif(UUID id) {
        Fournisseur fournisseur = fournisseurRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Fournisseur introuvable."));

        if (!fournisseur.isActif()) {
            throw new IllegalArgumentException("Le fournisseur est désactivé.");
        }

        return fournisseur;
    }

    private List<LigneCalculee> calculerLignes(List<DemandeLigne> demandes) {
        if (demandes == null || demandes.isEmpty() || demandes.size() > 1000) {
            throw new IllegalArgumentException(
                    "La commande doit contenir entre 1 et 1000 lignes.");
        }

        List<LigneCalculee> resultat = new ArrayList<>();

        for (DemandeLigne demande : demandes) {
            if (demande == null || demande.articleId() == null) {
                throw new IllegalArgumentException("Chaque ligne doit avoir un article.");
            }

            String conditionnement = texte(
                    demande.conditionnement(), "Le conditionnement", 100);

            BigDecimal quantite = decimalPositif(
                    demande.quantite(), "La quantité", 3);
            BigDecimal facteur = decimalPositif(
                    demande.quantiteParConditionnement(),
                    "La quantité par conditionnement",
                    3);
            BigDecimal prix = montant(demande.prixUnitaire(), "Le prix unitaire");

            BigDecimal quantiteBase;
            try {
                quantiteBase = quantite.multiply(facteur)
                        .setScale(3, RoundingMode.UNNECESSARY);
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException(
                        "La quantité en unité de base dépasse trois décimales.",
                        exception);
            }

            if (quantiteBase.precision() > 19) {
                throw new IllegalArgumentException("La quantité en unité de base est trop élevée.");
            }

            BigDecimal sousTotal = quantite.multiply(prix).setScale(2, RoundingMode.HALF_UP);

            if (sousTotal.precision() > 19) {
                throw new IllegalArgumentException("Le sous-total est trop élevé.");
            }

            resultat.add(new LigneCalculee(
                    demande.articleId(), conditionnement, quantite, facteur,
                    quantiteBase, prix, sousTotal));
        }

        return resultat;
    }

    private List<LigneCommande> construireLignes(List<LigneCalculee> lignes) {
        List<LigneCommande> resultat = new ArrayList<>();

        for (int position = 0; position < lignes.size(); position++) {
            LigneCalculee ligne = lignes.get(position);

            Article article = articleRepository.findById(ligne.articleId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Un article est introuvable."));

            if (!article.isActif()) {
                throw new IllegalArgumentException(
                        "Un article de la commande est désactivé.");
            }

            resultat.add(new LigneCommande(
                    article,
                    position,
                    ligne.conditionnement(),
                    ligne.quantite(),
                    ligne.facteur(),
                    ligne.quantiteBase(),
                    ligne.prix(),
                    ligne.sousTotal()));
        }

        return resultat;
    }

    private BigDecimal total(List<LigneCalculee> lignes) {
        BigDecimal resultat = BigDecimal.ZERO.setScale(2);

        for (LigneCalculee ligne : lignes) {
            resultat = resultat.add(ligne.sousTotal());
        }

        if (resultat.precision() > 19) {
            throw new IllegalArgumentException("Le total est trop élevé.");
        }

        return resultat;
    }

    private boolean memeCreation(
            Commande commande,
            UUID fournisseurId,
            String remarque,
            List<LigneCalculee> lignes,
            String auteur) {
        if (!commande.getCreePar().equals(auteur)
                || !commande.getFournisseur().getId().equals(fournisseurId)
                || !Objects.equals(commande.getRemarque(), remarque)
                || commande.getLignes().size() != lignes.size()) {
            return false;
        }

        for (int i = 0; i < lignes.size(); i++) {
            LigneCommande ancienne = commande.getLignes().get(i);
            LigneCalculee nouvelle = lignes.get(i);

            if (!ancienne.getArticle().getId().equals(nouvelle.articleId())
                    || !ancienne.getConditionnement().equals(nouvelle.conditionnement())
                    || ancienne.getQuantite().compareTo(nouvelle.quantite()) != 0
                    || ancienne.getQuantiteParConditionnement().compareTo(nouvelle.facteur()) != 0
                    || ancienne.getPrixUnitaire().compareTo(nouvelle.prix()) != 0) {
                return false;
            }
        }

        return true;
    }

    private String remarque(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        return texte(valeur, "La remarque", 1000);
    }

    private String texte(String valeur, String nom, int maximum) {
        if (valeur == null || valeur.isBlank() || valeur.trim().length() > maximum) {
            throw new IllegalArgumentException(
                    nom + " doit contenir entre 1 et " + maximum + " caractères.");
        }
        return valeur.trim();
    }

    private BigDecimal decimalPositif(BigDecimal valeur, String nom, int decimales) {
        if (valeur == null || valeur.signum() <= 0) {
            throw new IllegalArgumentException(nom + " doit être supérieur à zéro.");
        }

        try {
            BigDecimal resultat = valeur.setScale(decimales, RoundingMode.UNNECESSARY);
            if (resultat.precision() > 19) {
                throw new IllegalArgumentException(nom + " est trop élevé.");
            }
            return resultat;
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    nom + " dépasse le nombre de décimales autorisé.", exception);
        }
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

    private void audit(String auteur, String action, Commande commande) {
        journalAuditRepository.save(new JournalAudit(
                auteur,
                action,
                "Commande",
                commande.getId().toString(),
                commande.getReference()));
    }

    private CommandeDto dto(Commande commande) {
        boolean sousMinimum = commande.getMinimumCommande() != null
                && commande.getTotal().compareTo(commande.getMinimumCommande()) < 0;

        return new CommandeDto(
                commande.getId(),
                commande.getVersion(),
                commande.getCleOperation(),
                commande.getReference(),
                commande.getFournisseur().getId(),
                commande.getFournisseurNom(),
                commande.getMinimumCommande(),
                sousMinimum,
                commande.getStatut(),
                commande.getTotal(),
                commande.getRemarque(),
                commande.getCreeLe(),
                commande.getCreePar(),
                commande.getApprouveLe(),
                commande.getApprouvePar(),
                commande.getLignes().stream().map(this::ligneDto).toList());
    }

    private LigneDto ligneDto(LigneCommande ligne) {
        return new LigneDto(
                ligne.getId(),
                ligne.getArticle().getId(),
                ligne.getArticleReference(),
                ligne.getArticleDesignation(),
                ligne.getUniteBase(),
                ligne.getConditionnement(),
                ligne.getQuantite(),
                ligne.getQuantiteParConditionnement(),
                ligne.getQuantiteBase(),
                ligne.getPrixUnitaire(),
                ligne.getSousTotal());
    }

    private ResumeCommande resume(Commande commande) {
        return new ResumeCommande(
                commande.getId(),
                commande.getVersion(),
                commande.getReference(),
                commande.getFournisseurNom(),
                commande.getStatut(),
                commande.getTotal(),
                commande.getCreeLe());
    }

    private record LigneCalculee(
            UUID articleId,
            String conditionnement,
            BigDecimal quantite,
            BigDecimal facteur,
            BigDecimal quantiteBase,
            BigDecimal prix,
            BigDecimal sousTotal) {
    }
}