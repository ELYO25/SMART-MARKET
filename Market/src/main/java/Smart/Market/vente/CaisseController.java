package Smart.Market.vente;

import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ventes/caisse")
public class CaisseController {
    private final CaisseService service;

    public CaisseController(CaisseService service) {
        this.service = service;
    }

    @PostMapping("/ouverture")
    @ResponseStatus(HttpStatus.CREATED)
    public EtatCaisse ouvrir(
            @RequestBody OuvertureCaisse demande, Authentication auth) {
        return service.ouvrir(demande, auth.getName());
    }

    @GetMapping("/courante")
    public EtatCaisse courante() {
        return service.courante();
    }

    @GetMapping("/{id}")
    public EtatCaisse obtenir(@PathVariable("id") UUID id) {
        return service.obtenir(id);
    }

    @PostMapping("/{id}/mouvements")
    @ResponseStatus(HttpStatus.CREATED)
    public CaisseService.MouvementDto mouvement(
            @PathVariable("id") UUID id,
            @RequestBody SaisieMouvementCaisse demande,
            Authentication auth) {
        return service.enregistrer(id, demande, auth.getName());
    }

    @GetMapping("/{id}/mouvements")
    public CaisseService.PageMouvements lister(
            @PathVariable("id") UUID id,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.lister(id, page, taille);
    }

    @PostMapping("/{id}/cloture")
    public EtatCaisse cloturer(
            @PathVariable("id") UUID id,
            @RequestBody ClotureCaisse demande,
            Authentication auth) {
        return service.cloturer(id, demande, auth.getName());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> conflit() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.CONFLICT,
                        "Conflit de caisse ou clé déjà utilisée. Recharge et réessaie."));
    }
}