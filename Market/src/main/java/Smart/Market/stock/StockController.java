package Smart.Market.stock;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping("/lots")
    @ResponseStatus(HttpStatus.CREATED)
    public StockService.LotDto creerLot(
            @RequestBody StockService.DemandeLot demande) {
        return stockService.creerLot(demande);
    }

    @PostMapping("/mouvements")
    @ResponseStatus(HttpStatus.CREATED)
    public StockService.MouvementDto enregistrerMouvement(
            @RequestBody StockService.DemandeMouvement demande,
            Authentication authentification) {
        return stockService.enregistrer(demande, authentification.getName());
    }

    @GetMapping("/articles/{articleId}")
    public StockService.StockDto obtenirStock(
            @PathVariable("articleId") UUID articleId) {
        return stockService.obtenirStock(articleId);
    }

    @GetMapping("/articles/{articleId}/lots")
    public StockService.PageLots listerLots(
            @PathVariable("articleId") UUID articleId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return stockService.listerLots(articleId, page, taille);
    }

    @GetMapping("/articles/{articleId}/mouvements")
    public StockService.PageMouvements listerMouvements(
            @PathVariable("articleId") UUID articleId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return stockService.listerMouvements(articleId, page, taille);
    }
}