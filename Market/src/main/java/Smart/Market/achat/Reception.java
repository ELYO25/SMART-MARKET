package Smart.Market.achat;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import Smart.Market.stock.MouvementStock;
import Smart.Market.stock.StockService;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Entity
@Table(name = "reception_achat")
public class Reception {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "cle_operation", nullable = false, unique = true, updatable = false)
    UUID cleOperation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commande_id", nullable = false, updatable = false)
    Commande commande;

    @Column(nullable = false, length = 150, updatable = false)
    String auteur;

    @Column(name = "cree_le", nullable = false, updatable = false)
    Instant creeLe;

    @ElementCollection
    @CollectionTable(
            name = "reception_achat_ligne",
            joinColumns = @JoinColumn(name = "reception_id")
    )
    @OrderColumn(name = "position")
    List<Ligne> lignes = new ArrayList<>();

    protected Reception() {
    }

    Reception(UUID cleOperation, Commande commande, String auteur) {
        this.cleOperation = cleOperation;
        this.commande = commande;
        this.auteur = auteur;
        this.creeLe = Instant.now();
    }

    @Embeddable
    public static class Ligne {
        @Column(name = "ligne_commande_id", nullable = false)
        UUID ligneCommandeId;

        @Column(name = "article_id", nullable = false)
        UUID articleId;

        @Column(name = "lot_id")
        UUID lotId;

        @Column(nullable = false, precision = 19, scale = 3)
        BigDecimal quantite;

        @Column(name = "mouvement_id", nullable = false)
        UUID mouvementId;

        protected Ligne() {
        }

        Ligne(
                UUID ligneCommandeId,
                UUID articleId,
                UUID lotId,
                BigDecimal quantite,
                UUID mouvementId) {
            this.ligneCommandeId = ligneCommandeId;
            this.articleId = articleId;
            this.lotId = lotId;
            this.quantite = quantite;
            this.mouvementId = mouvementId;
        }
    }
}

@Service
class ReceptionService {
    private final CommandeRepository commandes;
    private final StockService stock;
    private final JournalAuditRepository audit;
    private final EntityManager em;

    ReceptionService(
            CommandeRepository commandes,
            StockService stock,
            JournalAuditRepository audit,
            EntityManager em) {
        this.commandes = commandes;
        this.stock = stock;
        this.audit = audit;
        this.em = em;
    }

    public record LigneDemandee(
            UUID ligneCommandeId,
            UUID lotId,
            BigDecimal quantite) {
    }

    public record Demande(
            UUID cleOperation,
            UUID commandeId,
            List<LigneDemandee> lignes) {
    }

    private record LigneValidee(
            LigneCommande ligne,
            UUID lotId,
            BigDecimal quantite) {
    }

    @Transactional
    public Map<String, Object> creer(Demande demande, String auteur) {
        if (demande == null
                || demande.cleOperation() == null
                || demande.commandeId() == null
                || demande.lignes() == null
                || demande.lignes().isEmpty()
                || demande.lignes().size() > 100) {
            throw new IllegalArgumentException(
                    "La clé, la commande et 1 à 100 lignes sont obligatoires.");
        }

        if (auteur == null || auteur.isBlank() || auteur.length() > 150) {
            throw new IllegalArgumentException("Auteur invalide.");
        }

        Commande commande = commandes.verrouillerParId(demande.commandeId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Commande introuvable."));

        if (commande.getStatut() != Commande.Statut.APPROUVEE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La commande doit être approuvée.");
        }

        Map<UUID, LigneCommande> parId = new HashMap<>();

        for (LigneCommande ligne : commande.getLignes()) {
            parId.put(ligne.getId(), ligne);
        }

        List<LigneValidee> lignes = new ArrayList<>();
        Set<String> combinaisons = new HashSet<>();

        for (LigneDemandee ligne : demande.lignes()) {
            if (ligne == null
                    || ligne.ligneCommandeId() == null
                    || ligne.quantite() == null
                    || ligne.quantite().signum() <= 0) {
                throw new IllegalArgumentException(
                        "Chaque ligne doit avoir un identifiant et une quantité positive.");
            }

            LigneCommande origine = parId.get(ligne.ligneCommandeId());

            if (origine == null) {
                throw new IllegalArgumentException(
                        "Une ligne n'appartient pas à cette commande.");
            }

            BigDecimal quantite;

            try {
                quantite = ligne.quantite().setScale(
                        3,
                        RoundingMode.UNNECESSARY);
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException(
                        "Trois décimales au maximum sont autorisées.",
                        exception);
            }

            if (quantite.precision() > 19) {
                throw new IllegalArgumentException("Quantité trop élevée.");
            }

            if (!combinaisons.add(
                    ligne.ligneCommandeId() + ":" + ligne.lotId())) {
                throw new IllegalArgumentException(
                        "Une ligne et un lot ne peuvent pas être répétés.");
            }

            lignes.add(new LigneValidee(origine, ligne.lotId(), quantite));
        }

        lignes.sort(
                Comparator.comparing(
                                (LigneValidee ligne) ->
                                        ligne.ligne().getArticle().getId())
                        .thenComparing(ligne -> ligne.ligne().getId())
                        .thenComparing(
                                LigneValidee::lotId,
                                Comparator.nullsFirst(
                                        Comparator.naturalOrder())));

        List<Reception> existantes = em.createQuery(
                        "select r from Reception r where r.cleOperation = :cle",
                        Reception.class)
                .setParameter("cle", demande.cleOperation())
                .setMaxResults(1)
                .getResultList();

        if (!existantes.isEmpty()) {
            Reception precedente = existantes.get(0);

            if (!precedente.commande.getId().equals(commande.getId())
                    || !precedente.auteur.equals(auteur)
                    || precedente.lignes.size() != lignes.size()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cette clé correspond à une autre réception.");
            }

            for (int i = 0; i < lignes.size(); i++) {
                Reception.Ligne ancienne = precedente.lignes.get(i);
                LigneValidee nouvelle = lignes.get(i);

                if (!ancienne.ligneCommandeId.equals(nouvelle.ligne().getId())
                        || !Objects.equals(ancienne.lotId, nouvelle.lotId())
                        || ancienne.quantite.compareTo(nouvelle.quantite()) != 0) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Cette clé correspond à une autre réception.");
                }
            }

            return presenter(precedente);
        }

        Map<UUID, BigDecimal> quantites = new HashMap<>();

        for (LigneValidee ligne : lignes) {
            quantites.merge(
                    ligne.ligne().getId(),
                    ligne.quantite(),
                    BigDecimal::add);
        }

        for (var entree : quantites.entrySet()) {
            BigDecimal dejaRecu = em.createQuery(
                            "select sum(l.quantite) from Reception r "
                                    + "join r.lignes l "
                                    + "where r.commande.id = :commandeId "
                                    + "and l.ligneCommandeId = :ligneId",
                            BigDecimal.class)
                    .setParameter("commandeId", commande.getId())
                    .setParameter("ligneId", entree.getKey())
                    .getSingleResult();

            if (dejaRecu == null) {
                dejaRecu = BigDecimal.ZERO;
            }

            if (dejaRecu.add(entree.getValue())
                    .compareTo(parId.get(entree.getKey()).getQuantiteBase()) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La quantité dépasse le reste à recevoir.");
            }
        }

        Reception reception = new Reception(
                demande.cleOperation(),
                commande,
                auteur);

        em.persist(reception);
        em.flush();

        for (LigneValidee ligne : lignes) {
            UUID articleId = ligne.ligne().getArticle().getId();

            StockService.MouvementDto mouvement = stock.enregistrer(
                    new StockService.DemandeMouvement(
                            UUID.randomUUID(),
                            articleId,
                            ligne.lotId(),
                            MouvementStock.Type.AJUSTEMENT_POSITIF,
                            ligne.quantite(),
                            "Réception commande " + commande.getReference()),
                    auteur);

            reception.lignes.add(new Reception.Ligne(
                    ligne.ligne().getId(),
                    articleId,
                    ligne.lotId(),
                    ligne.quantite(),
                    mouvement.id()));
        }

        em.flush();

        audit.save(new JournalAudit(
                auteur,
                "RECEPTION_COMMANDE",
                "Commande",
                commande.getId().toString(),
                reception.id.toString()));

        return presenter(reception);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtenir(UUID id) {
        Reception reception = em.find(Reception.class, id);

        if (reception == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Réception introuvable.");
        }

        return presenter(reception);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> lister(
            UUID commandeId,
            int page,
            int taille) {
        if (page < 0
                || taille < 1
                || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Pagination invalide.");
        }

        if (em.find(Commande.class, commandeId) == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Commande introuvable.");
        }

        return em.createQuery(
                        "select r from Reception r "
                                + "where r.commande.id = :id "
                                + "order by r.creeLe desc, r.id desc",
                        Reception.class)
                .setParameter("id", commandeId)
                .setFirstResult(page * taille)
                .setMaxResults(taille)
                .getResultList()
                .stream()
                .map(this::presenter)
                .toList();
    }

    private Map<String, Object> presenter(Reception reception) {
        Map<String, Object> resultat = new LinkedHashMap<>();
        resultat.put("id", reception.id);
        resultat.put("cleOperation", reception.cleOperation);
        resultat.put("commandeId", reception.commande.getId());
        resultat.put("auteur", reception.auteur);
        resultat.put("creeLe", reception.creeLe);

        List<Map<String, Object>> lignes = new ArrayList<>();

        for (Reception.Ligne ligne : reception.lignes) {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("ligneCommandeId", ligne.ligneCommandeId);
            details.put("articleId", ligne.articleId);
            details.put("lotId", ligne.lotId);
            details.put("quantite", ligne.quantite);
            details.put("mouvementId", ligne.mouvementId);
            lignes.add(details);
        }

        resultat.put("lignes", lignes);
        return resultat;
    }
}

@RestController
@RequestMapping("/api/achats/receptions")
class ReceptionController {
    private final ReceptionService service;

    ReceptionController(ReceptionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> creer(
            @RequestBody ReceptionService.Demande demande,
            Authentication authentication) {
        return service.creer(demande, authentication.getName());
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtenir(@PathVariable("id") UUID id) {
        return service.obtenir(id);
    }

    @GetMapping
    public List<Map<String, Object>> lister(
            @RequestParam("commandeId") UUID commandeId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(commandeId, page, taille);
    }
}