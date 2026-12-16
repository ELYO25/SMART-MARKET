package Smart.Market.catalogue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/catalogue")
public class CatalogueController {

    private final CatalogueService catalogueService;

    public CatalogueController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @PostMapping("/categories")
    public ResponseEntity<CatalogueService.CategorieDto> creerCategorie(
            @RequestBody CatalogueService.DemandeCategorie demande) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(catalogueService.creerCategorie(demande));
    }

    @GetMapping("/categories")
    public List<CatalogueService.CategorieDto> categories() {
        return catalogueService.listerCategories();
    }

    @PostMapping("/articles")
    public ResponseEntity<CatalogueService.ArticleDto> creerArticle(
            @RequestBody CatalogueService.DemandeArticle demande,
            Authentication authentification) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(catalogueService.creerArticle(
                        demande, authentification.getName()));
    }

    @PutMapping("/articles/{id}")
    public CatalogueService.ArticleDto modifierArticle(
            @PathVariable UUID id,
            @RequestBody CatalogueService.DemandeArticle demande,
            Authentication authentification) {
        return catalogueService.modifierArticle(
                id, demande, authentification.getName());
    }

    @GetMapping("/articles/{id}")
    public CatalogueService.ArticleDto article(@PathVariable UUID id) {
        return catalogueService.obtenirArticle(id);
    }

    @GetMapping("/articles/code/{code}")
    public CatalogueService.ArticleDto articleParCode(@PathVariable String code) {
        return catalogueService.obtenirParCodeBarres(code);
    }

    @GetMapping("/articles")
    public CatalogueService.PageArticles articles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int taille) {
        return catalogueService.listerArticles(page, taille);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> erreurValidation(
            IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            OptimisticLockingFailureException.class
    })
    public ResponseEntity<Map<String, String>> erreurConflit(Exception exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "message",
                "Conflit de données : vérifie la référence, les codes-barres et la version."));
    }
    
    @GetMapping("/articles/{id}/historique-prix")
    public List<CatalogueService.HistoriquePrixDto> historiquePrix(@PathVariable UUID id) {
        return catalogueService.historiquePrix(id);
    }
}