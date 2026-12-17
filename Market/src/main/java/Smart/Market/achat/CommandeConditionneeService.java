package Smart.Market.achat;

import Smart.Market.catalogue.ArticleRepository;
import Smart.Market.catalogue.ConditionnementService;
import Smart.Market.catalogue.ConversionConditionnement;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CommandeConditionneeService {

    private final ArticleRepository articles;
    private final CommandeRepository commandes;
    private final ConditionnementService conditionnements;
    private final CommandeService commandeService;

    public CommandeConditionneeService(
            ArticleRepository articles,
            CommandeRepository commandes,
            ConditionnementService conditionnements,
            CommandeService commandeService) {
        this.articles = articles;
        this.commandes = commandes;
        this.conditionnements = conditionnements;
        this.commandeService = commandeService;
    }

    @Transactional
    public CommandeService.CommandeDto creer(
            CommandeConditionneeCreation demande,
            String auteur) {
        if (demande == null
                || demande.cleOperation() == null
                || demande.fournisseurId() == null) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "La clé et le fournisseur sont obligatoires.");
        }

        List<CommandeService.DemandeLigne> lignes = convertir(demande.lignes());

        return commandeService.creer(
                new CommandeService.CreationCommande(
                        demande.cleOperation(),
                        demande.fournisseurId(),
                        demande.remarque(),
                        lignes),
                auteur);
    }

    @Transactional
    public CommandeService.CommandeDto modifier(
            UUID id,
            CommandeConditionneeModification demande,
            String auteur) {
        if (id == null || demande == null
                || demande.fournisseurId() == null
                || demande.version() == null) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "Commande, fournisseur et version sont obligatoires.");
        }

        commandes.verrouillerParId(id)
                .orElseThrow(() -> erreur(
                        HttpStatus.NOT_FOUND, "Commande introuvable."));

        List<CommandeService.DemandeLigne> lignes = convertir(demande.lignes());

        return commandeService.modifier(
                id,
                new CommandeService.ModificationCommande(
                        demande.fournisseurId(),
                        demande.remarque(),
                        lignes,
                        demande.version()),
                auteur);
    }

    private List<CommandeService.DemandeLigne> convertir(
            List<CommandeConditionneeLigne> demandes) {
        if (demandes == null || demandes.isEmpty() || demandes.size() > 1000) {
            throw erreur(
                    HttpStatus.BAD_REQUEST,
                    "La commande doit contenir entre 1 et 1000 lignes.");
        }

        for (CommandeConditionneeLigne ligne : demandes) {
            if (ligne == null
                    || ligne.articleId() == null
                    || ligne.conditionnementId() == null
                    || ligne.versionConditionnement() == null
                    || ligne.versionConditionnement() < 0) {
                throw erreur(
                        HttpStatus.BAD_REQUEST,
                        "Article, conditionnement et version sont obligatoires.");
            }
        }

        List<UUID> ids = demandes.stream()
                .map(CommandeConditionneeLigne::articleId)
                .distinct()
                .sorted()
                .toList();

        for (UUID id : ids) {
            articles.verrouillerParId(id)
                    .orElseThrow(() -> erreur(
                            HttpStatus.NOT_FOUND, "Article introuvable."));
        }

        List<CommandeService.DemandeLigne> resultat = new ArrayList<>();

        for (CommandeConditionneeLigne ligne : demandes) {
            ConversionConditionnement conversion = conditionnements.convertir(
                    ligne.articleId(),
                    ligne.conditionnementId(),
                    new ConditionnementService.DemandeConversion(ligne.quantite()));

            if (conversion.version() != ligne.versionConditionnement().longValue()) {
                throw erreur(
                        HttpStatus.CONFLICT,
                        "Le conditionnement a changé. Recharge-le.");
            }

            resultat.add(new CommandeService.DemandeLigne(
                    ligne.articleId(),
                    conversion.nom(),
                    ligne.quantite(),
                    conversion.quantiteParConditionnement(),
                    ligne.prixUnitaire()));
        }

        return resultat;
    }

    private ResponseStatusException erreur(HttpStatus statut, String message) {
        return new ResponseStatusException(statut, message);
    }
}