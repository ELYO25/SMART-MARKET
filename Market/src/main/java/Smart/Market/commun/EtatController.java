package Smart.Market.commun;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
public class EtatController {
    @GetMapping("/api/etat")
    public Map<String, String> obtenirEtat() {
        return Map.of(
                "application", "smart-market",
                "etat", "en ligne");
    }
}