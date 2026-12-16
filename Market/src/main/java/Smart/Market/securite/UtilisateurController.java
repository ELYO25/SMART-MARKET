package Smart.Market.securite;

import java.util.Map;
import java.util.UUID;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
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
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {

    private final GestionUtilisateursService gestion;

    public UtilisateurController(GestionUtilisateursService gestion) {
        this.gestion = gestion;
    }

    public record DemandeCreation(
            String identifiant,
            String motDePasse,
            String role) {
    }

    public record DemandeRole(String role) {
    }

    public record DemandeStatut(Boolean actif) {
    }

    @GetMapping
    public GestionUtilisateursService.PageUtilisateurs lister(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int taille) {
        return gestion.lister(page, taille);
    }

    @PostMapping
    public ResponseEntity<GestionUtilisateursService.UtilisateurDto> creer(
            @RequestBody DemandeCreation demande,
            Authentication authentification) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                gestion.creer(
                        demande.identifiant(),
                        demande.motDePasse(),
                        demande.role(),
                        authentification.getName()));
    }

    @PutMapping("/{id}/role")
    public GestionUtilisateursService.UtilisateurDto modifierRole(
            @PathVariable UUID id,
            @RequestBody DemandeRole demande,
            Authentication authentification) {
        return gestion.modifierRole(id, demande.role(), authentification.getName());
    }

    @PutMapping("/{id}/statut")
    public GestionUtilisateursService.UtilisateurDto modifierStatut(
            @PathVariable UUID id,
            @RequestBody DemandeStatut demande,
            Authentication authentification) {
        return gestion.modifierStatut(id, demande.actif(), authentification.getName());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> erreurValidation(
            IllegalArgumentException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            ConcurrencyFailureException.class
    })
    public ResponseEntity<Map<String, String>> erreurConflit(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "message",
                "Conflit de données. Actualise la liste et recommence."));
    }
}