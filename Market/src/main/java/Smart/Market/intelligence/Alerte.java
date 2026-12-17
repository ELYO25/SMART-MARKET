package Smart.Market.intelligence;

import Smart.Market.stock.AlerteLot;

public record Alerte(
        AlerteLot lot,
        String priorite,
        String explication,
        String actionProposee) {
}