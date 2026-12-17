package Smart.Market.synchronisation;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/synchronisation")
public class SynchronisationController {
    private final SynchronisationService service;

    public SynchronisationController(SynchronisationService service) {
        this.service = service;
    }

    @PostMapping("/depenses")
    public SynchronisationService.Resultat synchroniserDepense(
            @RequestBody SynchronisationService.DemandeDepense demande,
            Authentication authentication) {
        return service.synchroniserDepense(demande, authentication.getName());
    }

    @GetMapping("/depenses/{cleOperation}")
    public SynchronisationService.Resultat obtenir(
            @PathVariable("cleOperation") UUID cleOperation, Authentication authentication) {
        return service.obtenir(cleOperation, authentication.getName());
    }
}