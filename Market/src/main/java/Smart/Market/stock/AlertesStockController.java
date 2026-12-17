package Smart.Market.stock;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock/alertes")
public class AlertesStockController {

    private final AlertesStockService service;

    public AlertesStockController(AlertesStockService service) {
        this.service = service;
    }

    @GetMapping("/lots")
    public PageAlertesStock lots(
            @RequestParam(name = "jours", defaultValue = "7")
            int jours,

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "taille", defaultValue = "20")
            int taille) {
        return service.lots(jours, page, taille);
    }
}