package Smart.Market.intelligence;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalogue/intelligence")
public class ConseilPrixController {
    private final ConseilPrixService service;

    public ConseilPrixController(ConseilPrixService service) {
        this.service = service;
    }

    @GetMapping("/prix/{articleId}")
    public ConseilPrixService.Conseil calculer(
            @PathVariable("articleId") UUID articleId,
            @RequestParam("marge") BigDecimal marge) {
        return service.calculer(articleId, marge);
    }
}
