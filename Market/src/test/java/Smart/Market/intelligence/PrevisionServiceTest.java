package Smart.Market.intelligence;

import Smart.Market.catalogue.Article;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PrevisionServiceTest {

    @Mock
    private PrevisionRepository repository;

    @InjectMocks
    private PrevisionService service;

    private UUID articleId;

    @BeforeEach
    void preparer() {
        articleId = UUID.randomUUID();
    }

    private Article articleTest() {
        Article article = mock(Article.class);
        when(article.getId()).thenReturn(articleId);
        when(article.getReference()).thenReturn("TEST-001");
        when(article.getDesignation()).thenReturn("Article test");
        when(article.getUnite()).thenReturn("piece");
        return article;
    }

    private PrevisionRepository.VenteParUnite vente(
            String unite, String quantite) {
        var resultat = mock(PrevisionRepository.VenteParUnite.class);
        when(resultat.getArticleId()).thenReturn(articleId);
        when(resultat.getUnite()).thenReturn(unite);
        when(resultat.getQuantite()).thenReturn(new BigDecimal(quantite));
        return resultat;
    }

    private void articlesEtVentes(
            List<PrevisionRepository.VenteParUnite> ventes) {
        Article article = articleTest();

        when(repository.articlesActifs(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(article)));

        when(repository.ventes(
                any(Instant.class),
                any(Instant.class),
                anyList()))
                .thenReturn(ventes);
    }

    @Test
    void calculeUneEstimationPositive() {
        articlesEtVentes(List.of(vente("piece", "10.000")));

        var resultat = service.lister(30, 7, 0, 20);
        var ligne = resultat.articles().get(0);

        assertEquals("ESTIMATION_DISPONIBLE", ligne.statut());
        assertEquals(new BigDecimal("0.333333"), ligne.moyenneParJour());
        assertEquals(new BigDecimal("2.334"), ligne.quantiteEstimee());
        assertFalse(ligne.historiqueAutresUnites());
    }

    @Test
    void nePrevoitPasSansVente() {
        articlesEtVentes(List.of());

        var ligne = service.lister(30, 7, 0, 20).articles().get(0);

        assertEquals("AUCUNE_VENTE", ligne.statut());
        assertNull(ligne.moyenneParJour());
        assertNull(ligne.quantiteEstimee());
    }

    @Test
    void neMelangePasDesUnitesDifferentes() {
        articlesEtVentes(List.of(
                vente("piece", "10.000"),
                vente("kg", "2.000")));

        var ligne = service.lister(30, 7, 0, 20).articles().get(0);

        assertEquals("UNITES_DIFFERENTES", ligne.statut());
        assertTrue(ligne.historiqueAutresUnites());
        assertEquals(new BigDecimal("10.000"), ligne.quantiteVendue());
        assertNull(ligne.moyenneParJour());
        assertNull(ligne.quantiteEstimee());
    }

    @Test
    void refuseLesParametresInvalides() {
        assertThrows(ResponseStatusException.class,
                () -> service.lister(0, 7, 0, 20));

        assertThrows(ResponseStatusException.class,
                () -> service.lister(30, 366, 0, 20));

        assertThrows(ResponseStatusException.class,
                () -> service.lister(30, 7, -1, 20));

        verifyNoInteractions(repository);
    }
}