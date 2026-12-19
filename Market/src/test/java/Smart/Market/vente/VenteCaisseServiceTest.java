package Smart.Market.vente;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VenteCaisseServiceTest {
    @Mock VenteService ventes;
    @Mock VenteRepository venteRepository;
    @Mock SessionCaisseRepository sessions;
    @Mock EncaissementCaisseRepository encaissements;
    @Mock JournalAuditRepository audit;
    @InjectMocks VenteCaisseService service;

    VenteService.Demande demande;
    VenteService.VenteDto vente;

    @BeforeEach
    void preparer() {
        UUID cle = UUID.randomUUID();
        demande = new VenteService.Demande(cle, new BigDecimal("2000"), List.of());
        vente = new VenteService.VenteDto(UUID.randomUUID(), cle, "V-1", "admin",
                Instant.now(), new BigDecimal("1200.00"), "ESPECES",
                new BigDecimal("2000.00"), new BigDecimal("800.00"),
                List.of(), List.of());
    }

    @Test
    void enregistreLeTotalEtNonLaSommeRecue() {
        SessionCaisse session = new SessionCaisse(UUID.randomUUID(), BigDecimal.ZERO, "admin");
        session.id = UUID.randomUUID();
        when(ventes.creer(demande, "admin")).thenReturn(vente);
        when(sessions.verrouillerOuverte("PRINCIPALE")).thenReturn(Optional.of(session));
        assertEquals(vente, service.creer(demande, "admin"));
        verify(encaissements).save(argThat(e ->
                e.venteId.equals(vente.id())
                        && e.session == session
                        && e.montant.compareTo(new BigDecimal("1200")) == 0));
        verify(audit).save(any(JournalAudit.class));
    }

    @Test
    void repetitionDuneVenteExistanteNeRouvrePasLaCaisse() {
        when(venteRepository.existsByCleOperation(demande.cleOperation())).thenReturn(true);
        when(ventes.creer(demande, "admin")).thenReturn(vente);
        assertEquals(vente, service.creer(demande, "admin"));
        verifyNoInteractions(sessions, encaissements, audit);
    }

    @Test
    void venteNouvelleSansCaisseOuverteEstRefusee() {
        when(ventes.creer(demande, "admin")).thenReturn(vente);
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.creer(demande, "admin")).getStatusCode().value());
        verify(encaissements, never()).save(any());
        verifyNoInteractions(audit);
    }
}
