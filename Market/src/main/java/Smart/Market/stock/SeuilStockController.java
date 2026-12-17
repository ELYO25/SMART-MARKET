package Smart.Market.stock;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock")
public class SeuilStockController {

    private final SeuilStockService service;

    public SeuilStockController(SeuilStockService service) {
        this.service = service;
    }

    @PutMapping("/articles/{articleId}/seuil")
    public SeuilStockService.SeuilDto definir(
            @PathVariable("articleId") UUID articleId,
            @RequestBody SeuilStockService.DemandeSeuil demande,
            Authentication authentification) {
        return service.definir(articleId, demande, authentification.getName());
    }

    @GetMapping("/articles/{articleId}/seuil")
    public SeuilStockService.SeuilDto obtenir(@PathVariable("articleId") UUID articleId) {
        return service.obtenir(articleId);
    }

    @GetMapping("/alertes/seuils")
    public SeuilStockService.PageAlertes alertes(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.alertes(page, taille);
    }
}