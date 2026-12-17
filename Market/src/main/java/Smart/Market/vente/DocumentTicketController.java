package Smart.Market.vente;

import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ventes")
public class DocumentTicketController {

    private final DocumentTicketService service;

    public DocumentTicketController(DocumentTicketService service) {
        this.service = service;
    }

    @PostMapping("/{id}/duplicata.docx")
    public ResponseEntity<byte[]> telecharger(
            @PathVariable("id") UUID id,
            Authentication auth) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"ticket-duplicata.docx\"")
                .body(service.produire(id, auth.getName()));
    }
}