package Smart.Market.vente;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RemboursementCaisseServiceTest {
    @Mock VenteRepository ventes;
    @Mock RetourVenteRepository retours;
    @Mock SessionCaisseRepository sessions;
    @Mock RemboursementCaisseRepository remboursements;
    @Mock JournalAuditRepository audit;
    @Mock EntityManager em;
    @InjectMocks RemboursementCaisseService service;

    UUID venteId;
    UUID cle;
    Vente vente;

    @BeforeEach
    void preparer() {
        venteId = UUID.randomUUID();
        cle = UUID.randomUUID();
        vente = new Vente(UUID.randomUUID(), "admin",
                new BigDecimal("1200.00"), new BigDecimal("1500.00"));
        vente.id = venteId;
    }

    @Test
    void rembourseUneFoisEtRejoueSansDoubleMouvement() {
        SessionCaisse session = new SessionCaisse(UUID.randomUUID(), BigDecimal.ZERO, "admin");
        session.id = UUID.randomUUID();
        RetourVente retour = new RetourVente(vente, "Retour", "admin");
        when(ventes.verrouillerParId(venteId)).thenReturn(Optional.of(vente));
        when(remboursements.findByCleOperation(cle)).thenReturn(Optional.empty());
        when(retours.findByVenteId(venteId)).thenReturn(Optional.of(retour));
        when(sessions.verrouillerOuverte("PRINCIPALE")).thenReturn(Optional.of(session));
        when(remboursements.save(any())).thenAnswer(invocation -> {
            RemboursementCaisse r = invocation.getArgument(0);
            r.id = UUID.randomUUID();
            return r;
        });

        var premier = service.enregistrer(venteId, new RemboursementCaisseService.Demande(cle), "admin");
        assertEquals(new BigDecimal("1200.00"), premier.montant());
        var remboursement = new RemboursementCaisse(cle, venteId, session, premier.montant(), "admin");
        remboursement.id = premier.id();
        when(remboursements.findByCleOperation(cle)).thenReturn(Optional.of(remboursement));
        var rejoue = service.enregistrer(venteId, new RemboursementCaisseService.Demande(cle), "admin");

        assertEquals(premier.id(), rejoue.id());
        verify(remboursements, times(1)).save(any(RemboursementCaisse.class));
        verify(audit, times(1)).save(any(JournalAudit.class));
        verify(em, times(1)).flush();
    }

    @Test
    void interditUneNouvelleClePourUneVenteDejaRemboursee() {
        when(ventes.verrouillerParId(venteId)).thenReturn(Optional.of(vente));
        when(remboursements.findByVenteId(venteId))
                .thenReturn(Optional.of(mock(RemboursementCaisse.class)));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.enregistrer(venteId, new RemboursementCaisseService.Demande(cle), "admin"))
                .getStatusCode().value());
        verify(remboursements, never()).save(any());
        verifyNoInteractions(audit);
    }

    @Test
    void exigeUneAnnulationAvantLeRemboursement() {
        when(ventes.verrouillerParId(venteId)).thenReturn(Optional.of(vente));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.enregistrer(venteId, new RemboursementCaisseService.Demande(cle), "admin"))
                .getStatusCode().value());
        verifyNoInteractions(sessions, audit);
        verify(remboursements, never()).save(any());
    }

    @Test
    void refuseLeRemboursementSansCaisseOuverte() {
        when(ventes.verrouillerParId(venteId)).thenReturn(Optional.of(vente));
        when(retours.findByVenteId(venteId)).thenReturn(Optional.of(new RetourVente(vente, "Retour", "admin")));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.enregistrer(venteId, new RemboursementCaisseService.Demande(cle), "admin"))
                .getStatusCode().value());
        verify(remboursements, never()).save(any());
        verifyNoInteractions(audit);
    }

    @Test
    void interditLeReemploiDeLaCleParUnAutreAuteur() {
        when(ventes.verrouillerParId(venteId)).thenReturn(Optional.of(vente));
        SessionCaisse session = new SessionCaisse(UUID.randomUUID(), BigDecimal.ZERO, "admin");
        when(remboursements.findByCleOperation(cle)).thenReturn(Optional.of(
                new RemboursementCaisse(cle, venteId, session, BigDecimal.ONE, "admin")));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.enregistrer(venteId, new RemboursementCaisseService.Demande(cle), "autre"))
                .getStatusCode().value());
        verify(remboursements, never()).save(any());
        verifyNoInteractions(sessions, audit);
    }
}
