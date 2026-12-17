package Smart.Market.vente;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ventes/rapport")
public class ClassementVentesController {

    private final ClassementVentesService service;

    public ClassementVentesController(ClassementVentesService service) {
        this.service = service;
    }

    @GetMapping("/classement")
    public ClassementVentes lister(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au,

            @RequestParam(name = "limite", defaultValue = "20")
            int limite) {
        return service.lister(du, au, limite);
    }
}