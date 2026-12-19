package Smart.Market.intelligence;

import Smart.Market.stock.AlerteLot;
import Smart.Market.stock.AlertesStockService;
import Smart.Market.stock.PageAlertesStock;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConseilDlcServiceTest {
    @Test
    void recommandationsSelonEcheanceEtEtatArticle() {
        AlertesStockService alertes = mock(AlertesStockService.class);
        LocalDate jour = LocalDate.of(2026, 12, 17);
        var lots = List.of(lot(jour, -1, true), lot(jour, 0, true),
                lot(jour, 2, true), lot(jour, 3, true), lot(jour, 1, false));
        when(alertes.lots(7, 0, 20)).thenReturn(
                new PageAlertesStock(jour, jour.plusDays(7), 7, lots, 0, 20, 5));

        Insight result = new ConseilDlcService(alertes).lots(7, 0, 20);
        assertEquals(List.of("URGENTE", "HAUTE", "HAUTE", "A_SURVEILLER", "A_VERIFIER"),
                result.alertes().stream().map(Alerte::priorite).toList());
        assertTrue(result.alertes().get(0).actionProposee().contains("Retirer"));
        assertFalse(result.alertes().get(4).actionProposee().contains("réduction"));
        assertEquals(5, result.total());
        verify(alertes).lots(7, 0, 20);
        verifyNoMoreInteractions(alertes);
    }

    private AlerteLot lot(LocalDate jour, int restant, boolean actif) {
        return new AlerteLot(UUID.randomUUID(), "LOT", jour.plusDays(restant), restant,
                restant < 0 ? "PERIME" : "PROCHE", UUID.randomUUID(), "ART",
                "Article", "piece", actif, BigDecimal.ONE);
    }
}
