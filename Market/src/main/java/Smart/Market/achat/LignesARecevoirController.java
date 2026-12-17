package Smart.Market.achat;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/achats")
public class LignesARecevoirController {

    private final LignesARecevoirService service;

    public LignesARecevoirController(LignesARecevoirService service) {
        this.service = service;
    }

    @GetMapping("/lignes-a-recevoir")
    public PageLignesARecevoir lister(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(page, taille);
    }
}