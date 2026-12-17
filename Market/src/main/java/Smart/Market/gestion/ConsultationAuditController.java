package Smart.Market.gestion;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gestion/audit")
public class ConsultationAuditController {

    private final ConsultationAuditService service;

    public ConsultationAuditController(ConsultationAuditService service) {
        this.service = service;
    }

    @GetMapping
    public PageAudit lister(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au,

            @RequestParam(name = "acteur", required = false)
            String acteur,

            @RequestParam(name = "action", required = false)
            String action,

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "taille", defaultValue = "20")
            int taille) {
        return service.lister(du, au, acteur, action, page, taille);
    }
}