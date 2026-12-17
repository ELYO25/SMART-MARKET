package Smart.Market.intelligence;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/achats")
public class PrevisionController {

    private final PrevisionService service;

    public PrevisionController(PrevisionService service) {
        this.service = service;
    }

    @GetMapping("/previsions-ventes")
    public PrevisionService.PagePrevisions lister(
            @RequestParam(name = "joursHistorique", defaultValue = "30")
            int joursHistorique,

            @RequestParam(name = "joursPrevision", defaultValue = "7")
            int joursPrevision,

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "taille", defaultValue = "20")
            int taille) {
        return service.lister(joursHistorique, joursPrevision, page, taille);
    }
}