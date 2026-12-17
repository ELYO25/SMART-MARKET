package Smart.Market.vente;

import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ventes/caisse")
public class DocumentCaisseController {

    private final DocumentCaisseService service;

    public DocumentCaisseController(DocumentCaisseService service) {
        this.service = service;
    }

    @GetMapping("/{id}/document.docx")
    public ResponseEntity<byte[]> telecharger(@PathVariable("id") UUID id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"etat-caisse.docx\"")
                .body(service.produire(id));
    }
}