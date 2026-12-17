package Smart.Market.vente;

import Smart.Market.catalogue.ArticleRepository;
import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import Smart.Market.stock.Lot;
import Smart.Market.stock.MouvementStock;
import Smart.Market.stock.StockService;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RetourVenteService {

    private final VenteRepository ventes;
    private final RetourVenteRepository retours;
    private final ArticleRepository articles;
    private final StockService stock;
    private final JournalAuditRepository audit;
    private final EntityManager em;

    public RetourVenteService(
            VenteRepository ventes,
            RetourVenteRepository retours,
            ArticleRepository articles,
            StockService stock,
            JournalAuditRepository audit,
            EntityManager em) {
        this.ventes = ventes;
        this.retours = retours;
        this.articles = articles;
        this.stock = stock;
        this.audit = audit;
        this.em = em;
    }

    public record Demande(String motif) {
    }

    public record MouvementDto(
            UUID articleId,
            UUID lotId,
            BigDecimal quantite,
            UUID mouvementId) {
    }

    public record RetourDto(
            UUID id,
            UUID venteId,
            String venteReference,
            String motif,
            String auteur,
            Instant creeLe,
            BigDecimal montantARembourser,
            List<MouvementDto> mouvements) {
    }

    @Transactional
    public RetourDto annuler(UUID venteId, Demande demande, String auteur) {
        String motif = texte(
                demande == null ? null : demande.motif(),
                "Le motif",
                500);

        String auteurValide = texte(auteur, "L'auteur", 150);

        Vente vente = ventes.verrouillerParId(venteId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vente introuvable."));

        var precedent = retours.findByVenteId(venteId);

        if (precedent.isPresent()) {
            RetourVente retour = precedent.get();

            if (!retour.motif.equals(motif)
                    || !retour.auteur.equals(auteurValide)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cette vente est déjà annulée.");
            }

            return dto(retour);
        }

        if (vente.sorties.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Les sorties de stock de cette vente sont absentes.");
        }

        for (UUID articleId : vente.sorties.stream()
                .map(sortie -> sortie.articleId)
                .distinct()
                .sorted()
                .toList()) {
            var article = articles.verrouillerParId(articleId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Un article est introuvable."));

            if (!article.isActif()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Un article est désactivé ; réactive-le avant l'annulation.");
            }
        }

        for (Vente.Sortie sortie : vente.sorties) {
            if (sortie.lotId != null) {
                Lot lot = em.find(Lot.class, sortie.lotId);

                if (lot == null
                        || !lot.getArticle().getId().equals(sortie.articleId)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Un lot de la vente est introuvable.");
                }

                if (lot.getDateLimite() != null
                        && lot.getDateLimite().isBefore(LocalDate.now())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Un lot est périmé ; l'annulation avec remise en stock est impossible.");
                }
            }
        }

        RetourVente retour = new RetourVente(vente, motif, auteurValide);
        retours.save(retour);
        em.flush();

        for (Vente.Sortie sortie : vente.sorties) {
            StockService.MouvementDto mouvement = stock.enregistrer(
                    new StockService.DemandeMouvement(
                            UUID.randomUUID(),
                            sortie.articleId,
                            sortie.lotId,
                            MouvementStock.Type.AJUSTEMENT_POSITIF,
                            sortie.quantite,
                            "Annulation vente " + vente.reference),
                    auteurValide);

            retour.mouvements.add(new RetourVente.Mouvement(
                    sortie.articleId,
                    sortie.lotId,
                    sortie.quantite,
                    mouvement.id()));
        }

        audit.save(new JournalAudit(
                auteurValide,
                "ANNULATION_VENTE",
                "Vente",
                vente.id.toString(),
                motif));

        em.flush();
        return dto(retour);
    }

    @Transactional(readOnly = true)
    public RetourDto obtenir(UUID venteId) {
        return retours.findByVenteId(venteId)
                .map(this::dto)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Annulation introuvable."));
    }

    private RetourDto dto(RetourVente retour) {
        return new RetourDto(
                retour.id,
                retour.venteId,
                retour.venteReference,
                retour.motif,
                retour.auteur,
                retour.creeLe,
                retour.montantARembourser,
                retour.mouvements.stream()
                        .map(mouvement -> new MouvementDto(
                                mouvement.articleId,
                                mouvement.lotId,
                                mouvement.quantite,
                                mouvement.mouvementId))
                        .toList());
    }

    private String texte(String valeur, String nom, int maximum) {
        if (valeur == null
                || valeur.isBlank()
                || valeur.trim().length() > maximum) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    nom + " est invalide.");
        }

        return valeur.trim();
    }
}