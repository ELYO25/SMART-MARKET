package Smart.Market.gestion;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gestion/alertes")
public class AlertesPrixController {

    private final AlertesPrixService service;

    public AlertesPrixController(AlertesPrixService service) {
        this.service = service;
    }

    @GetMapping("/prix")
    public PageAlertesPrix lister(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(page, taille);
    }
}