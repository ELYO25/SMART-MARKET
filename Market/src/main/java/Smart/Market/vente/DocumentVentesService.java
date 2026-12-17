package Smart.Market.vente;

import Smart.Market.commun.DocumentWord;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class DocumentVentesService {

    private final RapportVentesQuotidienService rapports;

    public DocumentVentesService(RapportVentesQuotidienService rapports) {
        this.rapports = rapports;
    }

    public byte[] produire(LocalDate du, LocalDate au) {
        RapportVentesQuotidien rapport = rapports.lister(du, au);

        DocumentWord doc = new DocumentWord()
                .ajouter("RAPPORT QUOTIDIEN DES VENTES")
                .ajouter("Du " + rapport.du() + " au " + rapport.au()
                        + " — " + rapport.fuseauHoraire());

        for (JourVentes jour : rapport.jours()) {
            doc.ajouter("Date : " + jour.date())
                    .ajouter("Ventes : " + jour.nombreVentes()
                            + " ; montant : " + jour.montantVentes() + " Ar")
                    .ajouter("Annulations : " + jour.nombreAnnulations()
                            + " ; montant : " + jour.montantAnnulations() + " Ar")
                    .ajouter("Variation théorique : "
                            + jour.variationTheorique() + " Ar");
        }

        return doc.ajouter(
                "Une annulation ne confirme pas un remboursement effectif.")
                .produire();
    }
}