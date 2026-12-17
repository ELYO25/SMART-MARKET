package Smart.Market.vente;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ventes/{venteId}/annulation")
public class RetourVenteController {

    private final RetourVenteService service;

    public RetourVenteController(RetourVenteService service) {
        this.service = service;
    }

    @PostMapping
    public RetourVenteService.RetourDto annuler(
            @PathVariable("venteId") UUID venteId,
            @RequestBody RetourVenteService.Demande demande,
            Authentication authentication) {
        return service.annuler(venteId, demande, authentication.getName());
    }

    @GetMapping
    public RetourVenteService.RetourDto obtenir(
            @PathVariable("venteId") UUID venteId) {
        return service.obtenir(venteId);
    }
}