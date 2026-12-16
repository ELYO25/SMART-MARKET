package Smart.Market.achat;

import java.util.Map;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/achats/fournisseurs")
public class AchatController {

    private final AchatService achatService;

    public AchatController(AchatService achatService) {
        this.achatService = achatService;
    }

    @GetMapping
    public AchatService.PageFournisseurs lister(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int taille) {
        return achatService.listerFournisseurs(page, taille);
    }

    @GetMapping("/{id}")
    public AchatService.FournisseurDto obtenir(@PathVariable UUID id) {
        return achatService.obtenirFournisseur(id);
    }

    @PostMapping
    public ResponseEntity<AchatService.FournisseurDto> creer(
            @RequestBody AchatService.DemandeFournisseur demande,
            Authentication authentification) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(achatService.creerFournisseur(
                        demande, authentification.getName()));
    }

    @PutMapping("/{id}")
    public AchatService.FournisseurDto modifier(
            @PathVariable UUID id,
            @RequestBody AchatService.DemandeFournisseur demande,
            Authentication authentification) {
        return achatService.modifierFournisseur(
                id, demande, authentification.getName());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> erreurValidation(
            IllegalArgumentException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            OptimisticLockingFailureException.class
    })
    public ResponseEntity<Map<String, String>> erreurConflit(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "message",
                "Conflit de données. Vérifie le nom et recharge la fiche."));
    }
}