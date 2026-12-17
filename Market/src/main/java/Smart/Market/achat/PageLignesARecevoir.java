package Smart.Market.achat;

import java.util.List;

public record PageLignesARecevoir(
        List<LigneARecevoir> lignes,
        int page,
        int taille,
        long total) {
}