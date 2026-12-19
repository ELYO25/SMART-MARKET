package Smart.Market.achat;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FactureServiceTest {
    @Mock FactureRepository factures;
    @Mock CommandeRepository commandes;
    @Mock JournalAuditRepository audit;
    @Mock EntityManager em;
    @Mock Query verrouCle;
    @Mock TypedQuery<Facture> rechercheReglement;
    @Mock Commande commande;
    @Mock Fournisseur fournisseur;
    @InjectMocks FactureService service;

    UUID commandeId;
    UUID cle;
    DemandeFacture demande;

    @BeforeEach
    void preparer() {
        commandeId = UUID.randomUUID();
        cle = UUID.randomUUID();
        demande = new DemandeFacture(cle, commandeId, "FAC-10",
                LocalDate.of(2026, 12, 1), new BigDecimal("1250"));
    }

    @Test
    void creationEtRejeuNeCreentQuUneFacture() {
        UUID fournisseurId = UUID.randomUUID();
        when(commandes.verrouillerParId(commandeId)).thenReturn(Optional.of(commande));
        when(commande.getStatut()).thenReturn(Commande.Statut.APPROUVEE);
        when(commande.getFournisseur()).thenReturn(fournisseur);
        when(commande.getId()).thenReturn(commandeId);
        when(commande.getReference()).thenReturn("BC-10");
        when(fournisseur.getId()).thenReturn(fournisseurId);
        when(factures.save(any())).thenAnswer(invocation -> {
            Facture facture = invocation.getArgument(0);
            facture.id = UUID.randomUUID();
            return facture;
        });

        FactureDto premier = service.creer(demande, "admin");
        assertEquals(new BigDecimal("1250.00"), premier.montant());
        Facture existante = new Facture(cle, commande, "FAC-10", "fac-10",
                demande.dateFacture(), new BigDecimal("1250.00"), "admin");
        existante.id = premier.id();
        when(factures.findByCleOperation(cle)).thenReturn(Optional.of(existante));
        FactureDto rejoue = service.creer(demande, "admin");

        assertEquals(premier.id(), rejoue.id());
        verify(factures, times(1)).save(any());
        verify(em, times(1)).flush();
        verify(audit, times(1)).save(any(JournalAudit.class));
    }

    @Test
    void refuseUneCommandeNonApprouvee() {
        when(commandes.verrouillerParId(commandeId)).thenReturn(Optional.of(commande));
        when(commande.getStatut()).thenReturn(Commande.Statut.BROUILLON);
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.creer(demande, "admin")).getStatusCode().value());
        verify(factures, never()).save(any());
        verifyNoInteractions(audit, em);
    }

    @Test
    void refuseLeNumeroDejaUtilisePourLeFournisseur() {
        UUID fournisseurId = UUID.randomUUID();
        when(commandes.verrouillerParId(commandeId)).thenReturn(Optional.of(commande));
        when(commande.getStatut()).thenReturn(Commande.Statut.APPROUVEE);
        when(commande.getFournisseur()).thenReturn(fournisseur);
        when(fournisseur.getId()).thenReturn(fournisseurId);
        when(factures.findByFournisseur_IdAndNumeroNormalise(fournisseurId, "fac-10"))
                .thenReturn(Optional.of(mock(Facture.class)));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.creer(demande, "admin")).getStatusCode().value());
        verify(factures, never()).save(any());
        verifyNoInteractions(audit, em);
    }

    @Test
    void refuseUnMontantAvecTropDeDecimales() {
        var invalide = new DemandeFacture(cle, commandeId, "FAC-10",
                demande.dateFacture(), new BigDecimal("1.234"));
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.creer(invalide, "admin")).getStatusCode().value());
        verifyNoInteractions(factures, commandes, audit, em);
    }

    @Test
    void refuseUneEcheanceAnterieureALaFacture() {
        var invalide = new DemandeFacture(cle, commandeId, "FAC-10",
                demande.dateFacture(), new BigDecimal("1250"), demande.dateFacture().minusDays(1));
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.creer(invalide, "admin")).getStatusCode().value());
        verifyNoInteractions(factures, commandes, audit, em);
    }

    @Test
    void reglementExterneEstIdempotentEtNeDepassePasLaFacture() {
        UUID factureId = UUID.randomUUID();
        Facture facture = new Facture();
        facture.id = factureId;
        facture.montant = new BigDecimal("1000.00");
        facture.dateFacture = LocalDate.of(2026, 12, 1);
        when(em.createNativeQuery(anyString())).thenReturn(verrouCle);
        when(verrouCle.setParameter(eq("cle"), any())).thenReturn(verrouCle);
        when(em.createQuery(anyString(), eq(Facture.class))).thenReturn(rechercheReglement);
        when(rechercheReglement.setParameter(eq("cle"), any())).thenReturn(rechercheReglement);
        when(rechercheReglement.setMaxResults(1)).thenReturn(rechercheReglement);
        when(rechercheReglement.getResultList()).thenReturn(
                List.of(), List.of(facture), List.of(facture), List.of());
        when(em.find(Facture.class, factureId, LockModeType.PESSIMISTIC_WRITE)).thenReturn(facture);
        var reglement = new FactureService.DemandeReglement(cle, new BigDecimal("400"),
                LocalDate.of(2026, 12, 2), "VIR-1");

        var premier = service.enregistrerReglementExterne(factureId, reglement, "admin");
        assertEquals(new BigDecimal("600.00"), premier.soldeIndicatif());
        assertEquals(1, service.enregistrerReglementExterne(factureId, reglement, "admin")
                .reglements().size());
        var conflit = new FactureService.DemandeReglement(cle, new BigDecimal("401"),
                reglement.dateReglement(), "VIR-1");
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.enregistrerReglementExterne(factureId, conflit, "admin"))
                .getStatusCode().value());
        var depassement = new FactureService.DemandeReglement(UUID.randomUUID(),
                new BigDecimal("601"), reglement.dateReglement(), "VIR-2");
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.enregistrerReglementExterne(factureId, depassement, "admin"))
                .getStatusCode().value());
        verify(audit, times(1)).save(any(JournalAudit.class));
        verify(em, times(1)).flush();
    }

    @Test
    void renseigneUneEcheanceHistoriqueEtRefuseUneModificationPerimee() {
        UUID factureId = UUID.randomUUID();
        Facture facture = new Facture();
        facture.id = factureId;
        facture.commande = commande;
        facture.fournisseur = fournisseur;
        facture.dateFacture = LocalDate.of(2026, 12, 1);
        when(em.find(Facture.class, factureId, LockModeType.PESSIMISTIC_WRITE)).thenReturn(facture);
        LocalDate date = LocalDate.of(2027, 1, 1);

        assertEquals(date, service.modifierEcheance(factureId,
                new FactureService.ModificationEcheance(null, date), "admin").dateEcheance());
        assertEquals(date, service.modifierEcheance(factureId,
                new FactureService.ModificationEcheance(null, date), "admin").dateEcheance());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.modifierEcheance(factureId,
                        new FactureService.ModificationEcheance(null, date.plusDays(1)), "admin"))
                .getStatusCode().value());
        verify(audit, times(1)).save(any(JournalAudit.class));
        verify(em, times(1)).flush();
    }

    @Test
    void rejeuDeCreationResteValideApresModificationEcheance() {
        when(commande.getFournisseur()).thenReturn(fournisseur);
        when(commande.getId()).thenReturn(commandeId);
        Facture facture = new Facture(cle, commande, "FAC-10", "fac-10",
                demande.dateFacture(), new BigDecimal("1250.00"), "admin");
        facture.id = UUID.randomUUID();
        facture.dateEcheance = LocalDate.of(2027, 1, 1);
        when(factures.findByCleOperation(cle)).thenReturn(Optional.of(facture));

        assertEquals(facture.id, service.creer(demande, "admin").id());
        var autreEcheance = new DemandeFacture(cle, commandeId, "FAC-10",
                demande.dateFacture(), new BigDecimal("1250"), LocalDate.of(2027, 1, 1));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.creer(autreEcheance, "admin")).getStatusCode().value());
    }
}
