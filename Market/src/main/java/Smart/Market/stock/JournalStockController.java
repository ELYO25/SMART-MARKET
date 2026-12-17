package Smart.Market.stock;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock")
public class JournalStockController {

    private final JournalStockService service;

    public JournalStockController(JournalStockService service) {
        this.service = service;
    }

    @GetMapping("/journal")
    public PageJournalStock lister(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au,

            @RequestParam(name = "articleId", required = false)
            UUID articleId,

            @RequestParam(name = "type", required = false)
            MouvementStock.Type type,

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "taille", defaultValue = "20")
            int taille) {
        return service.lister(du, au, articleId, type, page, taille);
    }
}