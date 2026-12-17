package Smart.Market.vente;

import java.math.BigDecimal;
import java.util.UUID;

public record OuvertureCaisse(UUID cleOperation, BigDecimal fondInitial) {}