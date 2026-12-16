package Smart.Market.commun;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GestionErreurs {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> gererValidation(
            MethodArgumentNotValidException exception) {
        Map<String, String> erreurs = exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        erreur -> erreur.getField(),
                        erreur -> erreur.getDefaultMessage() == null
                                ? "Valeur invalide"
                                : erreur.getDefaultMessage(),
                        (premiere, suivante) -> premiere,
                        LinkedHashMap::new));

        ProblemDetail probleme = creerProbleme("Les données envoyées sont invalides.");
        probleme.setProperty("erreurs", erreurs);
        return ResponseEntity.badRequest().body(probleme);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> gererCorpsInvalide(
            HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest()
                .body(creerProbleme("Le corps de la requête est absent ou mal formé."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> gererStatut(
            ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .headers(exception.getHeaders())
                .body(exception.getBody());
    }

    private ProblemDetail creerProbleme(String detail) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                detail);
        probleme.setTitle("Requête invalide");
        return probleme;
    }
}