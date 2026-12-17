package Smart.Market.vente;

import java.util.List;

public record PageEncaissementsCaisse(
        List<EncaissementCaisseDto> encaissements,
        int page,
        int taille,
        long total) {}