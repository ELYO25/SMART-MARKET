package Smart.Market.achat;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/achats/commandes")
public class ExportCommandeController {

    private final ExportCommandeService service;

    public ExportCommandeController(ExportCommandeService service) {
        this.service = service;
    }

    @GetMapping("/{id}/export.csv")
    public ResponseEntity<byte[]> exporter(@PathVariable("id") UUID id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"commande.csv\"")
                .body(service.exporter(id));
    }
}