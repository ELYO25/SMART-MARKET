package Smart.Market.vente;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EncaissementCaisseDto(
        UUID id,
        UUID venteId,
        String venteReference,
        BigDecimal montant,
        Instant creeLe,
        String auteur) {}