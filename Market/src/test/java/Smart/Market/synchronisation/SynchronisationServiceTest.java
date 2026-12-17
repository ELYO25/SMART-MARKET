package Smart.Market.synchronisation;

import Smart.Market.gestion.CategorieDepense;
import Smart.Market.gestion.GestionService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SynchronisationServiceTest {
    @Mock OperationSynchroniseeRepository operations;
    @Mock GestionService gestion;
    @Mock EntityManager em;
    @Mock Query query;
    @InjectMocks SynchronisationService service;

    @Test
    void creationRejeuEtConflits() {
        UUID cle = UUID.randomUUID();
        UUID appareil = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        Instant date = Instant.parse("2026-01-02T03:04:05.123456789Z");
        LocalDate jour = LocalDate.of(2026, 1, 2);
        var depense = new GestionService.Creation(cle, CategorieDepense.TRANSPORT,
                "Transport test", new BigDecimal("1250"), jour);
        var dto = new GestionService.DepenseDto(id, 0, cle, depense.categorie(),
                depense.description(), new BigDecimal("1250.00"), jour, "admin",
                Instant.now(), false, null, null, null);
        var demande = new SynchronisationService.DemandeDepense(appareil, date, 0L, depense);
        when(em.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter(eq("cle"), any())).thenReturn(query);
        when(operations.findById(cle)).thenReturn(Optional.empty());
        when(gestion.creer(depense, "admin")).thenReturn(dto);
        var premier = service.synchroniserDepense(demande, "admin");
        assertFalse(premier.dejaSynchronisee());
        assertEquals(id, premier.depenseId());
        verify(em).persist(any(OperationSynchronisee.class));
        verify(em).flush();

        var operation = new OperationSynchronisee(appareil,
                date.truncatedTo(java.time.temporal.ChronoUnit.MICROS), dto);
        when(operations.findById(cle)).thenReturn(Optional.of(operation));
        assertTrue(service.synchroniserDepense(demande, "admin").dejaSynchronisee());
        verify(gestion, times(1)).creer(any(), anyString());

        var modifiee = new GestionService.Creation(cle, CategorieDepense.TRANSPORT,
                "Transport test", new BigDecimal("1251"), jour);
        var conflit = new SynchronisationService.DemandeDepense(appareil, date, 0L, modifiee);
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.synchroniserDepense(conflit, "admin")).getStatusCode().value());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.synchroniserDepense(demande, "autre")).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.obtenir(cle, "autre")).getStatusCode().value());
        var mauvaiseVersion = new SynchronisationService.DemandeDepense(appareil, date, 1L, depense);
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.synchroniserDepense(mauvaiseVersion, "admin")).getStatusCode().value());
    }
}