package Smart.Market.achat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface LignesARecevoirRepository extends Repository<LigneCommande, UUID> {

    interface LigneRestante {
        UUID getCommandeId();
        String getCommandeReference();
        String getFournisseur();
        UUID getLigneId();
        UUID getArticleId();
        String getArticleReference();
        String getDesignation();
        String getUnite();
        BigDecimal getQuantiteCommandee();
        BigDecimal getQuantiteRecue();
    }

    String RECUE = "(select coalesce(sum(x.quantite), 0) "
            + "from Reception r join r.lignes x "
            + "where r.commande = l.commande and x.ligneCommandeId = l.id)";

    String FILTRE = " from LigneCommande l "
            + "where l.commande.statut = :statut and l.quantiteBase > " + RECUE;

    String SELECTION = "select l.commande.id as commandeId, "
            + "l.commande.reference as commandeReference, "
            + "l.commande.fournisseurNom as fournisseur, "
            + "l.id as ligneId, l.article.id as articleId, "
            + "l.articleReference as articleReference, "
            + "l.articleDesignation as designation, "
            + "l.uniteBase as unite, l.quantiteBase as quantiteCommandee, "
            + RECUE + " as quantiteRecue";

    @Query(
            value = SELECTION + FILTRE
                    + " order by l.commande.creeLe asc, l.id asc",
            countQuery = "select count(l)" + FILTRE)
    Page<LigneRestante> chercher(
            @Param("statut") Commande.Statut statut,
            Pageable page);

    @Query(SELECTION + FILTRE
            + " and l.commande.id in :commandes"
            + " order by l.commande.id asc, l.id asc")
    List<LigneRestante> chercherParCommandes(
            @Param("statut") Commande.Statut statut,
            @Param("commandes") List<UUID> commandes);
}