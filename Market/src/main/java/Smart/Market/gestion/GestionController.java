package Smart.Market.gestion;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/api/gestion/depenses")
public class GestionController {

    private final GestionService service;

    public GestionController(GestionService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public List<CategorieDepense> categories() {
        return service.categories();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GestionService.DepenseDto creer(
            @RequestBody GestionService.Creation demande,
            Authentication authentication) {
        return service.creer(demande, authentication.getName());
    }

    @PostMapping("/{id}/annuler")
    public GestionService.DepenseDto annuler(
            @PathVariable("id") UUID id,
            @RequestBody GestionService.Annulation demande,
            Authentication authentication) {
        return service.annuler(id, demande, authentication.getName());
    }

    @GetMapping("/{id}")
    public GestionService.DepenseDto obtenir(@PathVariable("id") UUID id) {
        return service.obtenir(id);
    }

    @GetMapping
    public GestionService.PageDepenses lister(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au,

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "taille", defaultValue = "20")
            int taille) {
        return service.lister(du, au, page, taille);
    }

    @GetMapping("/bilan")
    public GestionService.BilanDepenses bilan(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au) {
        return service.bilan(du, au);
    }
}