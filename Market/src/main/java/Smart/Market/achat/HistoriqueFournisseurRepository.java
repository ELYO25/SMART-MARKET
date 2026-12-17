package Smart.Market.achat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface HistoriqueFournisseurRepository extends Repository<Commande, UUID> {

    interface TotalStatut {
        long getNombre();
        BigDecimal getMontant();
    }

    interface TotalUnite {
        String getUnite();
        BigDecimal getQuantite();
    }

    @Query("select count(c) as nombre, sum(c.total) as montant "
            + "from Commande c "
            + "where c.fournisseur.id = :fournisseurId "
            + "and c.creeLe >= :debut and c.creeLe < :fin "
            + "and c.statut = :statut")
    TotalStatut total(
            @Param("fournisseurId") UUID fournisseurId,
            @Param("debut") Instant debut,
            @Param("fin") Instant fin,
            @Param("statut") Commande.Statut statut);

    @Query("select l.uniteBase as unite, sum(l.quantiteBase) as quantite "
            + "from LigneCommande l "
            + "where l.commande.fournisseur.id = :fournisseurId "
            + "and l.commande.creeLe >= :debut and l.commande.creeLe < :fin "
            + "and l.commande.statut = :statut "
            + "group by l.uniteBase order by l.uniteBase")
    List<TotalUnite> quantitesCommandees(
            @Param("fournisseurId") UUID fournisseurId,
            @Param("debut") Instant debut,
            @Param("fin") Instant fin,
            @Param("statut") Commande.Statut statut);

    @Query("select l.uniteBase as unite, sum(x.quantite) as quantite "
            + "from Reception r join r.lignes x "
            + "join LigneCommande l on l.id = x.ligneCommandeId "
            + "and l.commande = r.commande "
            + "where r.commande.fournisseur.id = :fournisseurId "
            + "and r.commande.creeLe >= :debut and r.commande.creeLe < :fin "
            + "and r.commande.statut = :statut "
            + "group by l.uniteBase")
    List<TotalUnite> quantitesRecues(
            @Param("fournisseurId") UUID fournisseurId,
            @Param("debut") Instant debut,
            @Param("fin") Instant fin,
            @Param("statut") Commande.Statut statut);

    @Query(
            value = "select c from Commande c "
                    + "where c.fournisseur.id = :fournisseurId "
                    + "and c.creeLe >= :debut and c.creeLe < :fin "
                    + "order by c.creeLe desc, c.id desc",
            countQuery = "select count(c) from Commande c "
                    + "where c.fournisseur.id = :fournisseurId "
                    + "and c.creeLe >= :debut and c.creeLe < :fin")
    Page<Commande> historique(
            @Param("fournisseurId") UUID fournisseurId,
            @Param("debut") Instant debut,
            @Param("fin") Instant fin,
            Pageable page);
}