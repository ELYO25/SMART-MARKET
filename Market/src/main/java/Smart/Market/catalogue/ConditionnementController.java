package Smart.Market.catalogue;

import java.util.Map;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalogue/articles/{articleId}/conditionnements")
public class ConditionnementController {

    private final ConditionnementService service;

    public ConditionnementController(ConditionnementService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConditionnementService.ConditionnementDto creer(
            @PathVariable("articleId") UUID articleId,
            @RequestBody ConditionnementService.Demande demande,
            Authentication authentification) {
        return service.creer(articleId, demande, authentification.getName());
    }

    @PutMapping("/{id}")
    public ConditionnementService.ConditionnementDto modifier(
            @PathVariable("articleId") UUID articleId,
            @PathVariable("id") UUID id,
            @RequestBody ConditionnementService.Demande demande,
            Authentication authentification) {
        return service.modifier(articleId, id, demande, authentification.getName());
    }

    @GetMapping
    public ConditionnementService.PageConditionnements lister(
            @PathVariable("articleId") UUID articleId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(articleId, page, taille);
    }

    @PostMapping("/{id}/conversion")
    public ConversionConditionnement convertir(
            @PathVariable("articleId") UUID articleId,
            @PathVariable("id") UUID id,
            @RequestBody ConditionnementService.DemandeConversion demande) {
        return service.convertir(articleId, id, demande);
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            OptimisticLockingFailureException.class
    })
    public ResponseEntity<Map<String, String>> conflit(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "message", "Conflit de données. Recharge le conditionnement et réessaie."));
    }
}