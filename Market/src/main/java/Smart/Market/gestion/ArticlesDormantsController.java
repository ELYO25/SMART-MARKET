package Smart.Market.gestion;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gestion/rapports")
public class ArticlesDormantsController {

    private final ArticlesDormantsService service;

    public ArticlesDormantsController(ArticlesDormantsService service) {
        this.service = service;
    }

    @GetMapping("/dormants")
    public PageArticlesDormants lister(
            @RequestParam(name = "jours", defaultValue = "30")
            int jours,

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "taille", defaultValue = "20")
            int taille) {
        return service.lister(jours, page, taille);
    }
}