package Smart.Market.stock;

import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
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
class InventaireServiceTest {
    @Mock ArticleRepository articles;
    @Mock StockRepository stocks;
    @Mock StockService stockService;
    @Mock JournalAuditRepository audit;
    @Mock EntityManager em;
    @Mock TypedQuery<Long> nombreMouvements;
    @Mock Article article;
    @InjectMocks InventaireService service;

    UUID inventaireId;
    UUID articleId;
    Inventaire inventaire;

    @BeforeEach
    void preparer() {
        inventaireId = UUID.randomUUID();
        articleId = UUID.randomUUID();
        inventaire = new Inventaire(UUID.randomUUID(), "admin");
        inventaire.id = inventaireId;
        inventaire.version = 2L;
        inventaire.lignes.add(new Inventaire.Ligne(
                articleId, null, new BigDecimal("10.000"), 5L));
    }

    @Test
    void refuserLaVersionPerimeeSansModifierLeComptage() {
        when(em.find(Inventaire.class, inventaireId, LockModeType.PESSIMISTIC_WRITE))
                .thenReturn(inventaire);
        var demande = new InventaireService.Comptage(1L,
                List.of(new InventaireService.LigneComptee(articleId, null, new BigDecimal("11"))));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.compter(inventaireId, demande, "admin")).getStatusCode().value());
        assertNull(inventaire.lignes.get(0).quantiteComptee);
        verifyNoInteractions(stockService, audit);
        verify(em, never()).flush();
    }

    @Test
    void refuserUnComptageTropPrecis() {
        when(em.find(Inventaire.class, inventaireId, LockModeType.PESSIMISTIC_WRITE))
                .thenReturn(inventaire);
        var demande = new InventaireService.Comptage(2L,
                List.of(new InventaireService.LigneComptee(articleId, null, new BigDecimal("10.0001"))));
        assertThrows(IllegalArgumentException.class,
                () -> service.compter(inventaireId, demande, "admin"));
        assertNull(inventaire.lignes.get(0).quantiteComptee);
        verifyNoInteractions(stockService, audit);
    }

    @Test
    void refuserSiLeNombreDeMouvementsAChange() {
        inventaire.lignes.get(0).quantiteComptee = new BigDecimal("11.000");
        when(em.find(Inventaire.class, inventaireId, LockModeType.PESSIMISTIC_WRITE))
                .thenReturn(inventaire);
        when(articles.verrouillerParId(articleId)).thenReturn(Optional.of(article));
        when(em.createQuery(anyString(), eq(Long.class))).thenReturn(nombreMouvements);
        when(nombreMouvements.setParameter("articleId", articleId)).thenReturn(nombreMouvements);
        when(nombreMouvements.getSingleResult()).thenReturn(6L);
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.valider(inventaireId, new InventaireService.VersionDemandee(2L), "admin"))
                .getStatusCode().value());
        assertEquals(Inventaire.Statut.BROUILLON, inventaire.statut);
        verifyNoInteractions(stockService, audit);
    }

    @Test
    void appliqueUneSeuleFoisUnEcartPositif() {
        inventaire.lignes.get(0).quantiteComptee = new BigDecimal("11.500");
        when(em.find(Inventaire.class, inventaireId, LockModeType.PESSIMISTIC_WRITE))
                .thenReturn(inventaire);
        when(articles.verrouillerParId(articleId)).thenReturn(Optional.of(article));
        when(em.createQuery(anyString(), eq(Long.class))).thenReturn(nombreMouvements);
        when(nombreMouvements.setParameter("articleId", articleId)).thenReturn(nombreMouvements);
        when(nombreMouvements.getSingleResult()).thenReturn(5L);
        when(stocks.soldeSansLot(articleId)).thenReturn(new BigDecimal("10.000"));
        UUID mouvementId = UUID.randomUUID();
        when(stockService.enregistrer(any(), eq("admin"))).thenAnswer(invocation -> {
            StockService.DemandeMouvement demande = invocation.getArgument(0);
            return new StockService.MouvementDto(mouvementId, demande.cleOperation(), articleId,
                    null, demande.type(), demande.quantite(), demande.motif(), "admin", Instant.now());
        });

        var resultat = service.valider(inventaireId, new InventaireService.VersionDemandee(2L), "admin");
        assertEquals(Inventaire.Statut.VALIDE, resultat.statut());
        assertEquals(mouvementId, resultat.lignes().get(0).mouvementId());
        verify(stockService).enregistrer(argThat(d ->
                d.type() == MouvementStock.Type.AJUSTEMENT_POSITIF
                        && d.quantite().compareTo(new BigDecimal("1.500")) == 0), eq("admin"));
        verify(audit).save(any(JournalAudit.class));
        service.valider(inventaireId, new InventaireService.VersionDemandee(2L), "admin");
        verify(stockService, times(1)).enregistrer(any(), eq("admin"));
    }
}
