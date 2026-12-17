package Smart.Market.gestion;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gestion/depenses/rapport")
public class RapportCategoriesDepensesController {

    private final RapportCategoriesDepensesService service;

    public RapportCategoriesDepensesController(RapportCategoriesDepensesService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public RapportCategoriesDepenses obtenir(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au) {
        return service.obtenir(du, au);
    }
}