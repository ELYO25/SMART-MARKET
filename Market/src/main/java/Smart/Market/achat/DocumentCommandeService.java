package Smart.Market.achat;

import Smart.Market.commun.DocumentWord;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class DocumentCommandeService {

    private final CommandeService commandes;

    public DocumentCommandeService(CommandeService commandes) {
        this.commandes = commandes;
    }

    public byte[] produire(UUID id) {
        CommandeService.CommandeDto c = commandes.obtenir(id);

        DocumentWord doc = new DocumentWord()
                .ajouter("BON DE COMMANDE")
                .ajouter("Référence : " + c.reference())
                .ajouter("Statut : " + c.statut())
                .ajouter("Fournisseur : " + c.fournisseur())
                .ajouter("Création : " + c.creeLe());

        if (c.statut() == Commande.Statut.BROUILLON) {
            doc.ajouter("BROUILLON — NON APPROUVÉ");
        }

        for (CommandeService.LigneDto l : c.lignes()) {
            doc.ajouter(l.reference() + " — " + l.designation())
                    .ajouter(l.quantite().toPlainString() + " " + l.conditionnement()
                            + " de " + l.quantiteParConditionnement().toPlainString()
                            + " " + l.uniteBase()
                            + " ; prix : " + l.prixUnitaire().toPlainString()
                            + " Ar ; total : " + l.sousTotal().toPlainString() + " Ar");
        }

        doc.ajouter("Total commande : " + c.total().toPlainString() + " Ar");

        if (c.remarque() != null) {
            doc.ajouter("Remarque : " + c.remarque());
        }

        return doc.ajouter("Ce document ne confirme pas un paiement.").produire();
    }
}