package Smart.Market.vente;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import Smart.Market.catalogue.Article;
import Smart.Market.catalogue.ArticleRepository;
import jakarta.persistence.EntityManager;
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
import java.time.LocalDate;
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
    @Mock EntityManager em;
    @Mock TypedQuery<Vente> requeteVente;
    @Mock TypedQuery<Promotion> requetePromotions;
    @Mock ArticleRepository articles;
    @Mock Article article;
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

    @Test
    void remiseExigeUnMotifEtNePeutDepasserLeSousTotal() {
        VenteService serviceVente = new VenteService(null, null, null, null, em);
        var ligne = new VenteService.LigneDemandee(UUID.randomUUID(), BigDecimal.ONE,
                new BigDecimal("1000"));
        var sansMotif = new VenteService.Demande(UUID.randomUUID(), new BigDecimal("1000"),
                List.of(ligne), new BigDecimal("100"), null);
        var tropGrande = new VenteService.Demande(UUID.randomUUID(), new BigDecimal("1000"),
                List.of(ligne), new BigDecimal("1001"), "Motif");
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> serviceVente.creer(sansMotif, "admin")).getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> serviceVente.creer(tropGrande, "admin")).getStatusCode().value());
        verifyNoInteractions(em);
    }

    @Test
    void rejeuCompareLaRemiseEtSonMotifSansCreerDeNouvelleVente() {
        UUID cle = UUID.randomUUID();
        UUID articleId = UUID.randomUUID();
        Vente existante = new Vente(cle, "admin", new BigDecimal("900.00"),
                new BigDecimal("1000.00"));
        existante.id = UUID.randomUUID();
        existante.montantRemise = new BigDecimal("100.00");
        existante.motifRemise = "Geste commercial";
        existante.lignes.add(new Vente.Ligne(articleId, "A", "Article", "piece",
                new BigDecimal("1.000"), new BigDecimal("1000.00"), new BigDecimal("1000.00")));
        when(em.createQuery(anyString(), eq(Vente.class))).thenReturn(requeteVente);
        when(requeteVente.setParameter("cle", cle)).thenReturn(requeteVente);
        when(requeteVente.setMaxResults(1)).thenReturn(requeteVente);
        when(requeteVente.getResultList()).thenReturn(List.of(existante));
        VenteService serviceVente = new VenteService(null, null, null, null, em);
        var ligne = new VenteService.LigneDemandee(articleId, BigDecimal.ONE, new BigDecimal("1000"));
        var demandeRemise = new VenteService.Demande(cle, new BigDecimal("1000"),
                List.of(ligne), new BigDecimal("100"), "Geste commercial");
        var rejoue = serviceVente.creer(demandeRemise, "admin");
        assertEquals(new BigDecimal("900.00"), rejoue.total());
        assertEquals(new BigDecimal("100.00"), rejoue.montantRemise());
        var modifiee = new VenteService.Demande(cle, new BigDecimal("1000"),
                List.of(ligne), new BigDecimal("101"), "Geste commercial");
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> serviceVente.creer(modifiee, "admin")).getStatusCode().value());
        verify(em, never()).persist(any());
    }

    @Test
    void promotionActiveRefuseLesChevauchements() {
        UUID article = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 19);
        when(em.createQuery(anyString(), eq(Promotion.class))).thenReturn(requetePromotions);
        when(requetePromotions.setParameter("article", article)).thenReturn(requetePromotions);
        when(requetePromotions.setParameter("date", date)).thenReturn(requetePromotions);
        when(requetePromotions.setMaxResults(2)).thenReturn(requetePromotions);
        Promotion promotion = new Promotion();
        when(requetePromotions.getResultList()).thenReturn(List.of(), List.of(promotion),
                List.of(promotion, new Promotion()));

        assertNull(PromotionService.active(em, article, date));
        assertSame(promotion, PromotionService.active(em, article, date));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> PromotionService.active(em, article, date)).getStatusCode().value());
    }

    @Test
    void promotionNePeutPasRendreLePrixPlusEleveQueLePrixNormal() {
        UUID articleId = UUID.randomUUID();
        Promotion promotion = new Promotion();
        promotion.id = UUID.randomUUID();
        promotion.prixPromotionnel = new BigDecimal("900.00");
        when(articles.findById(articleId)).thenReturn(Optional.of(article));
        when(article.isActif()).thenReturn(true);
        when(article.getPrixVente()).thenReturn(new BigDecimal("1000.00"), new BigDecimal("800.00"),
                new BigDecimal("800.00"));
        when(em.createQuery(anyString(), eq(Promotion.class))).thenReturn(requetePromotions);
        when(requetePromotions.setParameter(eq("article"), eq(articleId))).thenReturn(requetePromotions);
        when(requetePromotions.setParameter(eq("date"), any(LocalDate.class))).thenReturn(requetePromotions);
        when(requetePromotions.setMaxResults(2)).thenReturn(requetePromotions);
        when(requetePromotions.getResultList()).thenReturn(List.of(promotion));
        PromotionService servicePromotion = new PromotionService(articles, em);

        assertEquals(new BigDecimal("900.00"), servicePromotion.prix(articleId).prixApplicable());
        var prixNormal = servicePromotion.prix(articleId);
        assertEquals(new BigDecimal("800.00"), prixNormal.prixApplicable());
        assertNull(prixNormal.promotionId());
    }

    @Test
    void repartitLesCentimesDeRemiseSansPerte() {
        var repartition = VenteService.repartirRemise(
                List.of(new BigDecimal("1.00"), new BigDecimal("1.00"), new BigDecimal("1.00")),
                new BigDecimal("1.00"));
        assertEquals(List.of(new BigDecimal("0.34"), new BigDecimal("0.33"),
                new BigDecimal("0.33")), repartition);
        assertEquals(new BigDecimal("1.00"),
                repartition.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        assertEquals(List.of(new BigDecimal("0.00"), new BigDecimal("0.01")),
                VenteService.repartirRemise(
                        List.of(new BigDecimal("0.00"), new BigDecimal("1.00")),
                        new BigDecimal("0.01")));
        assertEquals(List.of(new BigDecimal("0.00")),
                VenteService.repartirRemise(List.of(new BigDecimal("0.00")),
                        new BigDecimal("0.00")));
    }
}
