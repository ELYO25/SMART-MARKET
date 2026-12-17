package Smart.Market.intelligence;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/ventes/intelligence")
public class ControleCaisseController {
    private final ControleCaisseService service;

    public ControleCaisseController(ControleCaisseService service) {
        this.service = service;
    }

    @GetMapping("/caisse/{sessionId}")
    public ControleCaisseService.Controle examiner(
            @PathVariable("sessionId") UUID sessionId,
            @RequestParam(name = "seuil", defaultValue = "0") BigDecimal seuil) {
        return service.examiner(sessionId, seuil);
    }
}
