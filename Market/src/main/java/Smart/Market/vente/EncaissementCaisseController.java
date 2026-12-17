package Smart.Market.vente;

import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ventes/caisse")
public class EncaissementCaisseController {

    private final VenteCaisseService service;

    public EncaissementCaisseController(VenteCaisseService service) {
        this.service = service;
    }

    @GetMapping("/{id}/encaissements")
    public PageEncaissementsCaisse lister(
            @PathVariable("id") UUID id,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(id, page, taille);
    }
}