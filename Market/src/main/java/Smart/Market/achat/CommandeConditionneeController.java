package Smart.Market.achat;

import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/achats/commandes")
public class CommandeConditionneeController {

    private final CommandeConditionneeService service;

    public CommandeConditionneeController(CommandeConditionneeService service) {
        this.service = service;
    }

    @PostMapping("/avec-conditionnements")
    @ResponseStatus(HttpStatus.CREATED)
    public CommandeService.CommandeDto creer(
            @RequestBody CommandeConditionneeCreation demande,
            Authentication authentification) {
        return service.creer(demande, authentification.getName());
    }

    @PutMapping("/{id}/avec-conditionnements")
    public CommandeService.CommandeDto modifier(
            @PathVariable("id") UUID id,
            @RequestBody CommandeConditionneeModification demande,
            Authentication authentification) {
        return service.modifier(id, demande, authentification.getName());
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            OptimisticLockingFailureException.class
    })
    public ResponseEntity<ProblemDetail> conflit(RuntimeException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Conflit de données. Recharge la commande et les conditionnements.");

        return ResponseEntity.status(HttpStatus.CONFLICT).body(probleme);
    }
}