package Smart.Market.catalogue;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalogue")
public class RechercheArticleController {

    private final RechercheArticleService service;

    public RechercheArticleController(RechercheArticleService service) {
        this.service = service;
    }

    @GetMapping("/recherche")
    public PageRecherche chercher(
            @RequestParam("texte") String texte,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return service.chercher(texte, page, taille);
    }
}