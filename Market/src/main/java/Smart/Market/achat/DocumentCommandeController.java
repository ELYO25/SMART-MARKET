package Smart.Market.achat;

import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/achats/commandes")
public class DocumentCommandeController {

    private final DocumentCommandeService service;

    public DocumentCommandeController(DocumentCommandeService service) {
        this.service = service;
    }

    @GetMapping("/{id}/document.docx")
    public ResponseEntity<byte[]> telecharger(@PathVariable("id") UUID id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"bon-commande.docx\"")
                .body(service.produire(id));
    }
}