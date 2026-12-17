package Smart.Market.intelligence;

import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConseilPrixServiceTest {
    @Mock ArticleRepository articles;
    @Mock Article article;
    @InjectMocks ConseilPrixService service;
    UUID id;

    @BeforeEach
    void preparer() {
        id = UUID.randomUUID();
    }

    @Test
    void calculeLePrixEtLesSimulationsSansModifierLArticle() {
        when(articles.findById(id)).thenReturn(Optional.of(article));
        when(article.getCoutAchat()).thenReturn(new BigDecimal("1000.00"));
        when(article.getPrixVente()).thenReturn(new BigDecimal("1200.00"));

        var resultat = service.calculer(id, new BigDecimal("20"));
        assertEquals(new BigDecimal("1300.00"), resultat.prixSuggere());
        assertEquals(new BigDecimal("1140.00"), resultat.simulations().get(0).prix());
        assertEquals(new BigDecimal("140.00"), resultat.simulations().get(0).margeUnitaire());
        assertEquals(new BigDecimal("12.28"), resultat.simulations().get(0).tauxMarge());
        assertEquals(new BigDecimal("1260.00"), resultat.simulations().get(2).prix());
        verify(articles, never()).save(any());
    }

    @Test
    void respecteUnMultipleDeCentDejaExact() {
        when(articles.findById(id)).thenReturn(Optional.of(article));
        when(article.getCoutAchat()).thenReturn(new BigDecimal("800.00"));
        when(article.getPrixVente()).thenReturn(new BigDecimal("0.00"));
        var resultat = service.calculer(id, new BigDecimal("20.00"));
        assertEquals(new BigDecimal("1000.00"), resultat.prixSuggere());
        assertNull(resultat.simulations().get(1).tauxMarge());
    }

    @Test
    void refuseLesMargesInvalidesAvantTouteLecture() {
        for (String valeur : new String[]{"-1", "100", "12.345"}) {
            assertEquals(400, assertThrows(ResponseStatusException.class,
                    () -> service.calculer(id, new BigDecimal(valeur))).getStatusCode().value());
        }
        verifyNoInteractions(articles);
    }

    @Test
    void refuseUnArticleInconnu() {
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.calculer(id, BigDecimal.TEN)).getStatusCode().value());
    }

    @Test
    void refuseUnCoutNulEtUnPrixHorsLimites() {
        when(articles.findById(id)).thenReturn(Optional.of(article));
        when(article.getCoutAchat()).thenReturn(BigDecimal.ZERO, new BigDecimal("99999999999999999.99"));
        when(article.getPrixVente()).thenReturn(BigDecimal.ONE);
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.calculer(id, BigDecimal.ZERO)).getStatusCode().value());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.calculer(id, new BigDecimal("99.99"))).getStatusCode().value());
    }
}
