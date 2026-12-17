package Smart.Market.intelligence;

import Smart.Market.stock.AlerteLot;
import Smart.Market.stock.AlertesStockService;
import Smart.Market.stock.PageAlertesStock;
import org.springframework.stereotype.Service;

@Service
public class ConseilDlcService {
    private final AlertesStockService alertes;

    public ConseilDlcService(AlertesStockService alertes) {
        this.alertes = alertes;
    }

    public Insight lots(int jours, int page, int taille) {
        PageAlertesStock resultat = alertes.lots(jours, page, taille);
        return new Insight(resultat.dateReference(), resultat.dateLimite(),
                resultat.jours(), resultat.alertes().stream().map(this::conseil).toList(),
                resultat.page(), resultat.taille(), resultat.total());
    }

    private Alerte conseil(AlerteLot lot) {
        if (lot.joursRestants() < 0) {
            return new Alerte(lot, "URGENTE", "La date limite est dépassée.",
                    "Retirer le lot de la vente et vérifier son traitement en perte.");
        }
        if (!lot.articleActif()) {
            return new Alerte(lot, "A_VERIFIER", "L'article est inactif et le lot approche de sa date limite.",
                    "Contrôler le lot et décider du traitement du stock.");
        }
        if (lot.joursRestants() <= 2) {
            return new Alerte(lot, "HAUTE", "La date limite est dans deux jours ou moins.",
                    "Vérifier le lot et envisager une réduction, après validation.");
        }
        return new Alerte(lot, "A_SURVEILLER", "La date limite approche.",
                "Vérifier le lot et envisager sa mise en avant, après validation.");
    }
}
