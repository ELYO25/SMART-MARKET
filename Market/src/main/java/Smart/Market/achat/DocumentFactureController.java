package Smart.Market.achat;

import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/achats/factures")
public class DocumentFactureController {

    private final DocumentFactureService service;

    public DocumentFactureController(DocumentFactureService service) {
        this.service = service;
    }

    @GetMapping("/{id}/fiche.docx")
    public ResponseEntity<byte[]> telecharger(@PathVariable("id") UUID id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"fiche-facture.docx\"")
                .body(service.produire(id));
    }
}