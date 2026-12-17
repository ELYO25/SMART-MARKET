package Smart.Market.vente;

import Smart.Market.commun.ExportCsv;

import java.time.LocalDate;

import org.springframework.stereotype.Service;

@Service
public class ExportVentesService {

    private final RapportVentesQuotidienService rapports;

    public ExportVentesService(RapportVentesQuotidienService rapports) {
        this.rapports = rapports;
    }

    public byte[] exporter(LocalDate du, LocalDate au) {
        RapportVentesQuotidien rapport = rapports.lister(du, au);
        ExportCsv csv = new ExportCsv();

        csv.ajouter(
                "date",
                "nombre_ventes",
                "montant_ventes",
                "nombre_annulations",
                "montant_annulations",
                "variation_theorique");

        for (JourVentes jour : rapport.jours()) {
            csv.ajouter(
                    jour.date(),
                    jour.nombreVentes(),
                    jour.montantVentes(),
                    jour.nombreAnnulations(),
                    jour.montantAnnulations(),
                    jour.variationTheorique());
        }

        return csv.octets();
    }
}