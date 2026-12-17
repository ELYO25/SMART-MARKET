package Smart.Market.vente;

import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ventes/{venteId}/remboursement")
public class RemboursementCaisseController {

    private final RemboursementCaisseService service;

    public RemboursementCaisseController(RemboursementCaisseService service) {
        this.service = service;
    }

    @PostMapping
    public RemboursementCaisseService.Dto enregistrer(
            @PathVariable("venteId") UUID id,
            @RequestBody RemboursementCaisseService.Demande demande,
            Authentication auth) {
        return service.enregistrer(id, demande, auth.getName());
    }

    @GetMapping
    public RemboursementCaisseService.Dto obtenir(
            @PathVariable("venteId") UUID id) {
        return service.obtenir(id);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> conflit() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.CONFLICT,
                        "Remboursement ou clé déjà enregistré."));
    }
}