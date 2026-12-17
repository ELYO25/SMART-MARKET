package Smart.Market.achat;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/achats/fournisseurs/{fournisseurId}")
public class HistoriqueFournisseurController {

    private final HistoriqueFournisseurService service;

    public HistoriqueFournisseurController(HistoriqueFournisseurService service) {
        this.service = service;
    }

    @GetMapping("/bilan-achats")
    public BilanFournisseur bilan(
            @PathVariable("fournisseurId") UUID fournisseurId,
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        return service.bilan(fournisseurId, du, au);
    }

    @GetMapping("/historique-commandes")
    public HistoriqueFournisseur historique(
            @PathVariable("fournisseurId") UUID fournisseurId,
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.historique(fournisseurId, du, au, page, taille);
    }
}