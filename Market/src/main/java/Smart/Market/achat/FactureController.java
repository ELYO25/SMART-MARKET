package Smart.Market.achat;

import java.util.UUID;
import java.time.LocalDate;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/achats/factures")
public class FactureController {

    private final FactureService service;

    public FactureController(FactureService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FactureDto creer(
            @RequestBody DemandeFacture demande,
            Authentication authentification) {
        return service.creer(demande, authentification.getName());
    }

    @GetMapping("/{id}")
    public FactureDto obtenir(@PathVariable("id") UUID id) {
        return service.obtenir(id);
    }

    @GetMapping
    public FactureService.PageFactures lister(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(page, taille);
    }

    @GetMapping("/echeances")
    public FactureService.PageFactures echeances(
            @RequestParam("jusquAu") LocalDate jusquAu,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.echeances(jusquAu, page, taille);
    }

    @PutMapping("/{id}/echeance")
    public FactureDto modifierEcheance(
            @PathVariable("id") UUID id,
            @RequestBody FactureService.ModificationEcheance demande,
            Authentication authentification) {
        return service.modifierEcheance(id, demande, authentification.getName());
    }

    @PostMapping("/{id}/reglements-externes")
    public FactureService.ReglementsFacture enregistrerReglementExterne(
            @PathVariable("id") UUID id,
            @RequestBody FactureService.DemandeReglement demande,
            Authentication authentification) {
        return service.enregistrerReglementExterne(id, demande, authentification.getName());
    }

    @GetMapping("/{id}/reglements-externes")
    public FactureService.ReglementsFacture obtenirReglements(
            @PathVariable("id") UUID id) {
        return service.obtenirReglements(id);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> conflit() {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Conflit de données : vérifie la clé et le numéro de facture.");

        return ResponseEntity.status(HttpStatus.CONFLICT).body(probleme);
    }
}