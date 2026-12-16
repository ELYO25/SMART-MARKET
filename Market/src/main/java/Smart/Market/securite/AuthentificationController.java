package Smart.Market.securite;

import java.util.Map;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthentificationController {

    private final JetonService jetonService;

    public AuthentificationController(JetonService jetonService) {
        this.jetonService = jetonService;
    }

    public record DemandeConnexion(String identifiant, String motDePasse) {
    }

    @PostMapping("/api/auth/connexion")
    public ResponseEntity<?> connexion(@RequestBody DemandeConnexion demande) {
        return jetonService.connecter(demande.identifiant(), demande.motDePasse())
                .<ResponseEntity<?>>map(connexion ->
                        ResponseEntity.ok()
                                .cacheControl(CacheControl.noStore())
                                .body(connexion))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Identifiants invalides ou compte indisponible.")));
    }

    @GetMapping("/api/auth/moi")
    public Map<String, Object> moi(Authentication authentification) {
        return Map.of(
                "identifiant", authentification.getName(),
                "permissions", authentification.getAuthorities().stream()
                        .map(autorisation -> autorisation.getAuthority())
                        .sorted()
                        .toList());
    }

    @PostMapping("/api/auth/deconnexion")
    public ResponseEntity<Void> deconnexion(
            @RequestHeader("Authorization") String authorization) {
        jetonService.deconnecter(authorization.substring(7));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/admin/verification")
    public Map<String, String> verifierAdministration() {
        return Map.of("message", "Accès administrateur autorisé.");
    }
}