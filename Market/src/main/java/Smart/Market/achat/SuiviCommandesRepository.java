package Smart.Market.achat;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface SuiviCommandesRepository extends Repository<Commande, UUID> {

    String FILTRE = " from Commande c "
            + "where c.statut = :statut and exists ("
            + "select l.id from LigneCommande l "
            + "where l.commande = c and l.quantiteBase > ("
            + "select coalesce(sum(x.quantite), 0) "
            + "from Reception r join r.lignes x "
            + "where r.commande = c and x.ligneCommandeId = l.id"
            + "))";

    @Query(
            value = "select c from Commande c "
                    + "join fetch c.fournisseur "
                    + "where c.statut = :statut and exists ("
                    + "select l.id from LigneCommande l "
                    + "where l.commande = c and l.quantiteBase > ("
                    + "select coalesce(sum(x.quantite), 0) "
                    + "from Reception r join r.lignes x "
                    + "where r.commande = c and x.ligneCommandeId = l.id"
                    + ")) "
                    + "order by c.approuveLe asc, c.id asc",
            countQuery = "select count(c)" + FILTRE)
    Page<Commande> chercher(
            @Param("statut") Commande.Statut statut,
            Pageable page);
}