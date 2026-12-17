package Smart.Market.achat;

import java.util.List;

public record HistoriqueFournisseur(
        List<CommandeService.ResumeCommande> commandes,
        int page,
        int taille,
        long total) {
}