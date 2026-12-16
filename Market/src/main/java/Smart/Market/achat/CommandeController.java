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
@RequestMapping("/api/achats/commandes")
public class CommandeController {

    private final CommandeService commandeService;

    public CommandeController(CommandeService commandeService) {
        this.commandeService = commandeService;
    }

    @PostMapping
    public ResponseEntity<CommandeService.CommandeDto> creer(
            @RequestBody CommandeService.CreationCommande demande,
            Authentication authentification) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                commandeService.creer(demande, authentification.getName()));
    }

    @GetMapping
    public CommandeService.PageCommandes lister(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int taille) {
        return commandeService.lister(page, taille);
    }

    @GetMapping("/{id}")
    public CommandeService.CommandeDto obtenir(@PathVariable UUID id) {
        return commandeService.obtenir(id);
    }

    @PutMapping("/{id}")
    public CommandeService.CommandeDto modifier(
            @PathVariable UUID id,
            @RequestBody CommandeService.ModificationCommande demande,
            Authentication authentification) {
        return commandeService.modifier(id, demande, authentification.getName());
    }

    @PostMapping("/{id}/approuver")
    public CommandeService.CommandeDto approuver(
            @PathVariable UUID id,
            @RequestBody CommandeService.ApprobationCommande demande,
            Authentication authentification) {
        return commandeService.approuver(id, demande, authentification.getName());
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
                "Conflit de données. Recharge la commande ou réessaie avec la même clé."));
    }
}