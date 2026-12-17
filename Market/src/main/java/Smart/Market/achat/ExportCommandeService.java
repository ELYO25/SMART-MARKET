package Smart.Market.achat;

import Smart.Market.commun.ExportCsv;

import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
public class ExportCommandeService {

    private final CommandeService commandes;

    public ExportCommandeService(CommandeService commandes) {
        this.commandes = commandes;
    }

    public byte[] exporter(UUID id) {
        CommandeService.CommandeDto commande = commandes.obtenir(id);
        ExportCsv csv = new ExportCsv();

        csv.ajouter(
                "commande",
                "fournisseur",
                "statut",
                "reference_article",
                "designation",
                "unite_base",
                "conditionnement",
                "quantite_conditionnements",
                "quantite_par_conditionnement",
                "quantite_base",
                "prix_unitaire",
                "sous_total",
                "total_commande");

        for (CommandeService.LigneDto ligne : commande.lignes()) {
            csv.ajouter(
                    commande.reference(),
                    commande.fournisseur(),
                    commande.statut().name(),
                    ligne.reference(),
                    ligne.designation(),
                    ligne.uniteBase(),
                    ligne.conditionnement(),
                    ligne.quantite(),
                    ligne.quantiteParConditionnement(),
                    ligne.quantiteBase(),
                    ligne.prixUnitaire(),
                    ligne.sousTotal(),
                    commande.total());
        }

        return csv.octets();
    }
}