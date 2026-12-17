package Smart.Market.achat;

import Smart.Market.commun.DocumentWord;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class DocumentFactureService {

    private final FactureService factures;

    public DocumentFactureService(FactureService factures) {
        this.factures = factures;
    }

    public byte[] produire(UUID id) {
        FactureDto f = factures.obtenir(id);

        return new DocumentWord()
                .ajouter("FICHE D'ENREGISTREMENT DE FACTURE FOURNISSEUR")
                .ajouter("Cette fiche ne remplace pas la facture du fournisseur.")
                .ajouter("Numéro fournisseur : " + f.numero())
                .ajouter("Fournisseur : " + f.fournisseur())
                .ajouter("Commande : " + f.commandeReference())
                .ajouter("Date de la facture : " + f.dateFacture())
                .ajouter("Montant enregistré : " + f.montant().toPlainString() + " Ar")
                .ajouter("Enregistrée le : " + f.creeLe() + " par " + f.creePar())
                .ajouter("Cette fiche ne confirme pas un paiement.")
                .produire();
    }
}