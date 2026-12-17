package Smart.Market.vente;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ventes/rapport")
public class RapportVentesController {

    private final RapportVentesService service;

    public RapportVentesController(RapportVentesService service) {
        this.service = service;
    }

    @GetMapping("/bilan")
    public BilanVentes bilan(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au) {
        return service.bilan(du, au);
    }

    @GetMapping("/etats")
    public RapportVentesService.PageEtats lister(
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

    @GetMapping("/etats/{id}")
    public EtatVente obtenir(@PathVariable("id") UUID id) {
        return service.obtenir(id);
    }
}