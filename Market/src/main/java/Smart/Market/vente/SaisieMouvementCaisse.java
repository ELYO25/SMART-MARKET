package Smart.Market.vente;

import java.math.BigDecimal;
import java.util.UUID;

public record SaisieMouvementCaisse(
        UUID cleOperation,
        MouvementCaisse.Type type,
        BigDecimal montant,
        String motif) {}