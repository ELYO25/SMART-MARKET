package Smart.Market.vente;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ventes/rapport")
public class DocumentVentesController {

    private final DocumentVentesService service;

    public DocumentVentesController(DocumentVentesService service) {
        this.service = service;
    }

    @GetMapping("/quotidien.docx")
    public ResponseEntity<byte[]> telecharger(
            @RequestParam("du")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate du,

            @RequestParam("au")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate au) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"ventes-quotidien.docx\"")
                .body(service.produire(du, au));
    }
}