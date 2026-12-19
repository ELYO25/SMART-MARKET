package Smart.Market.vente;

import Smart.Market.commun.DocumentWord;
import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentTicketService {
    private final VenteService ventes;
    private final RapportVentesService rapports;
    private final JournalAuditRepository audit;

    public DocumentTicketService(
            VenteService ventes,
            RapportVentesService rapports,
            JournalAuditRepository audit) {
        this.ventes = ventes;
        this.rapports = rapports;
        this.audit = audit;
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public byte[] produire(UUID id, String auteur) {
        VenteService.VenteDto vente = ventes.obtenir(id);
        EtatVente etat = rapports.obtenir(id);

        DocumentWord doc = new DocumentWord()
                .ajouter("DUPLICATA — TICKET DE VENTE")
                .ajouter("Référence : " + vente.reference())
                .ajouter("Date : " + DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                        .withZone(ZoneId.of("Indian/Antananarivo"))
                        .format(vente.creeLe()))
                .ajouter("Vendeur : " + vente.creePar());

        if (etat.annulee()) {
            doc.ajouter("VENTE ANNULÉE — remboursement à vérifier");
        }

        for (VenteService.LigneDto ligne : vente.lignes()) {
            doc.ajouter(ligne.designation() + " (" + ligne.reference() + ")")
                    .ajouter(ligne.quantite().toPlainString() + " " + ligne.unite()
                            + " x " + ligne.prixUnitaire().toPlainString()
                            + " Ar = " + ligne.sousTotal().toPlainString() + " Ar");
        }

        if (vente.montantRemise().signum() > 0) {
            doc.ajouter("Sous-total : "
                    + vente.total().add(vente.montantRemise()).toPlainString() + " Ar")
                    .ajouter("Remise : " + vente.montantRemise().toPlainString() + " Ar");
        }
        doc.ajouter("Total : " + vente.total().toPlainString() + " Ar")
                .ajouter("Paiement : " + vente.moyenPaiement())
                .ajouter("Reçu : " + vente.montantRecu().toPlainString() + " Ar")
                .ajouter("Rendu : " + vente.monnaieRendue().toPlainString() + " Ar");

        byte[] resultat = doc.produire();

        audit.save(new JournalAudit(
                auteur,
                "EXPORT_DUPLICATA_VENTE",
                "Vente",
                id.toString(),
                vente.reference()));

        return resultat;
    }
}