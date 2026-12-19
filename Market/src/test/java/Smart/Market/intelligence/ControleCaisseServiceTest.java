package Smart.Market.intelligence;

import Smart.Market.vente.CaisseService;
import Smart.Market.vente.EtatCaisse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ControleCaisseServiceTest {
    @Mock CaisseService caisses;
    @InjectMocks ControleCaisseService service;
    UUID id;

    @BeforeEach
    void preparer() {
        id = UUID.randomUUID();
    }

    @Test
    void identifieLesEcartsPositifsEtNegatifsSansAccuser() {
        when(caisses.obtenir(id)).thenReturn(etat(false, "100.01"), etat(false, "-100.01"));
        var plus = service.examiner(id, new BigDecimal("100"));
        var moins = service.examiner(id, new BigDecimal("100"));
        assertTrue(plus.aVerifier());
        assertTrue(moins.aVerifier());
        assertEquals("A_VERIFIER", plus.statut());
        assertEquals(new BigDecimal("-100.01"), moins.ecart());
        verify(caisses, times(2)).obtenir(id);
        verifyNoMoreInteractions(caisses);
    }

    @Test
    void leSeuilEstStrictEtLaCaisseOuverteResteEnAttente() {
        when(caisses.obtenir(id)).thenReturn(etat(false, "-100.00"), etat(true, null));
        assertFalse(service.examiner(id, new BigDecimal("100")).aVerifier());
        var ouverte = service.examiner(id, BigDecimal.ZERO);
        assertEquals("EN_ATTENTE_CLOTURE", ouverte.statut());
        assertNull(ouverte.ecart());
        assertFalse(ouverte.aVerifier());
    }

    @Test
    void refuseLesSeuilsInvalidesSansLireLaCaisse() {
        for (String valeur : new String[]{"-1", "0.001", "100000000000000000"}) {
            assertEquals(400, assertThrows(ResponseStatusException.class,
                    () -> service.examiner(id, new BigDecimal(valeur))).getStatusCode().value());
        }
        verifyNoInteractions(caisses);
    }

    @Test
    void signaleUnEtatClotureIncoherent() {
        when(caisses.obtenir(id)).thenReturn(etat(false, null));
        assertThrows(IllegalStateException.class, () -> service.examiner(id, BigDecimal.ZERO));
    }

    private EtatCaisse etat(boolean ouverte, String ecart) {
        return new EtatCaisse(id, ouverte, Instant.now(), "admin", BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, ouverte ? null : Instant.now(),
                ouverte ? null : "admin", ouverte ? null : BigDecimal.ZERO, null,
                ecart == null ? null : new BigDecimal(ecart));
    }
}
