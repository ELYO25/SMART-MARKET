package Smart.Market.stock;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock/inventaires")
public class InventaireController {
    private final InventaireService service;

    public InventaireController(InventaireService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventaireService.InventaireDto creer(
            @RequestBody InventaireService.Creation demande,
            Authentication authentication) {
        return service.creer(demande, authentication.getName());
    }

    @PutMapping("/{id}/comptage")
    public InventaireService.InventaireDto compter(
            @PathVariable("id") UUID id,
            @RequestBody InventaireService.Comptage demande,
            Authentication authentication) {
        return service.compter(id, demande, authentication.getName());
    }

    @PostMapping("/{id}/valider")
    public InventaireService.InventaireDto valider(
            @PathVariable("id") UUID id,
            @RequestBody InventaireService.VersionDemandee demande,
            Authentication authentication) {
        return service.valider(id, demande, authentication.getName());
    }

    @PostMapping("/{id}/annuler")
    public InventaireService.InventaireDto annuler(
            @PathVariable("id") UUID id,
            @RequestBody InventaireService.VersionDemandee demande,
            Authentication authentication) {
        return service.annuler(id, demande, authentication.getName());
    }

    @GetMapping("/{id}")
    public InventaireService.InventaireDto obtenir(
            @PathVariable("id") UUID id) {
        return service.obtenir(id);
    }

    @GetMapping
    public InventaireService.PageInventaires lister(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(page, taille);
    }
}