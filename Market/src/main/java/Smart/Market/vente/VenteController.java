package Smart.Market.vente;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ventes")
public class VenteController {

    private final VenteService service;
    private final VenteCaisseService caisse;

    public VenteController(VenteService service, VenteCaisseService caisse) {
        this.service = service;
        this.caisse = caisse;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VenteService.VenteDto creer(
            @RequestBody VenteService.Demande demande,
            Authentication authentication) {
        return caisse.creer(demande, authentication.getName());
    }

    @GetMapping("/{id}")
    public VenteService.VenteDto obtenir(@PathVariable("id") UUID id) {
        return service.obtenir(id);
    }

    @GetMapping
    public VenteService.PageVentes lister(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(page, taille);
    }
}