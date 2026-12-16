package Smart.Market.vente;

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
@RequestMapping("/api/ventes")
public class VenteController {
    private final VenteService service;

    public VenteController(VenteService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VenteService.VenteDto creer(
            @RequestBody VenteService.Demande demande,
            Authentication authentication) {
        return service.creer(demande, authentication.getName());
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