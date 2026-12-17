package Smart.Market.gestion;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gestion/rapports")
public class RapportPertesStockController {

    private final RapportPertesStockService service;

    public RapportPertesStockController(RapportPertesStockService service) {
        this.service = service;
    }

    @GetMapping("/pertes")
    public RapportPertesStock obtenir(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au,

            @RequestParam(name = "limite", defaultValue = "20")
            int limite) {
        return service.obtenir(du, au, limite);
    }
}