package Smart.Market.achat;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/achats")
public class SuiviCommandesController {

    private final SuiviCommandesService service;

    public SuiviCommandesController(SuiviCommandesService service) {
        this.service = service;
    }

    @GetMapping("/commandes-a-recevoir")
    public SuiviCommandesService.PageCommandesEnAttente lister(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(page, taille);
    }
}