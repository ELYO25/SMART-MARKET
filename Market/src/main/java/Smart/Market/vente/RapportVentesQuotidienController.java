package Smart.Market.vente;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ventes/rapport")
public class RapportVentesQuotidienController {

    private final RapportVentesQuotidienService service;

    public RapportVentesQuotidienController(
            RapportVentesQuotidienService service) {
        this.service = service;
    }

    @GetMapping("/quotidien")
    public RapportVentesQuotidien lister(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au) {
        return service.lister(du, au);
    }
}