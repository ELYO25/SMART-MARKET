package Smart.Market.vente;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EtatCaisse(
        UUID id,
        boolean ouverte,
        Instant ouvertLe,
        String ouvertPar,
        BigDecimal fondInitial,
        BigDecimal totalEntreesManuelles,
        BigDecimal totalSortiesManuelles,
        BigDecimal totalVentes,
        BigDecimal totalRemboursements,
        BigDecimal soldeTheoriqueManuel,
        BigDecimal soldeTheorique,
        Instant fermeLe,
        String fermePar,
        BigDecimal montantCompte,
        BigDecimal ecartManuel,
        BigDecimal ecart) {}