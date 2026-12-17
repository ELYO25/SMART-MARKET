package Smart.Market.achat;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LignesARecevoirService {

    private final LignesARecevoirRepository lignes;

    public LignesARecevoirService(LignesARecevoirRepository lignes) {
        this.lignes = lignes;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageLignesARecevoir lister(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagination invalide.");
        }

        Page<LignesARecevoirRepository.LigneRestante> resultat =
                lignes.chercher(Commande.Statut.APPROUVEE, PageRequest.of(page, taille));

        List<LigneARecevoir> reponse = resultat.getContent().stream()
                .map(ligne -> new LigneARecevoir(
                        ligne.getCommandeId(),
                        ligne.getCommandeReference(),
                        ligne.getFournisseur(),
                        ligne.getLigneId(),
                        ligne.getArticleId(),
                        ligne.getArticleReference(),
                        ligne.getDesignation(),
                        ligne.getUnite(),
                        ligne.getQuantiteCommandee(),
                        ligne.getQuantiteRecue(),
                        ligne.getQuantiteCommandee().subtract(ligne.getQuantiteRecue())))
                .toList();

        return new PageLignesARecevoir(
                reponse,
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }
}