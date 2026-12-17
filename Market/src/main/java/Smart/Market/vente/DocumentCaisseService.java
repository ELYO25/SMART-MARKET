package Smart.Market.vente;

import Smart.Market.commun.DocumentWord;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class DocumentCaisseService {

    private final CaisseService caisse;

    public DocumentCaisseService(CaisseService caisse) {
        this.caisse = caisse;
    }

    public byte[] produire(UUID id) {
        EtatCaisse s = caisse.obtenir(id);

        DocumentWord doc = new DocumentWord()
                .ajouter(s.ouverte()
                        ? "ÉTAT DE CAISSE PROVISOIRE"
                        : "ÉTAT DE CAISSE CLÔTURÉ")
                .ajouter("Session : " + s.id())
                .ajouter("Ouverture : " + s.ouvertLe())
                .ajouter("Responsable : " + s.ouvertPar())
                .ajouter("Fond initial : " + s.fondInitial() + " Ar")
                .ajouter("Entrées manuelles : " + s.totalEntreesManuelles() + " Ar")
                .ajouter("Sorties manuelles : " + s.totalSortiesManuelles() + " Ar")
                .ajouter("Ventes enregistrées : " + s.totalVentes() + " Ar")
                .ajouter("Remboursements enregistrés : " + s.totalRemboursements() + " Ar")
                .ajouter("Solde théorique : " + s.soldeTheorique() + " Ar");

        if (!s.ouverte()) {
            doc.ajouter("Clôture : " + s.fermeLe())
                    .ajouter("Clôturé par : " + s.fermePar())
                    .ajouter("Montant compté : " + s.montantCompte() + " Ar")
                    .ajouter("Écart : " + s.ecart() + " Ar");
        }

        return doc.ajouter(
                "Les anciennes ventes non liées à une caisse ne sont pas incluses.")
                .produire();
    }
}