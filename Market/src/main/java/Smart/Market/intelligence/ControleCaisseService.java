package Smart.Market.intelligence;

import Smart.Market.vente.CaisseService;
import Smart.Market.vente.EtatCaisse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class ControleCaisseService {
    private final CaisseService caisses;

    public ControleCaisseService(CaisseService caisses) {
        this.caisses = caisses;
    }

    public record Controle(UUID sessionId, String statut, boolean aVerifier,
                           BigDecimal ecart, BigDecimal seuil,
                           String explication) {
    }

    public Controle examiner(UUID sessionId, BigDecimal seuil) {
        if (sessionId == null || seuil == null || seuil.signum() < 0) {
            throw erreur("La session et un seuil positif ou nul sont obligatoires.");
        }
        BigDecimal seuilValide;
        try {
            seuilValide = seuil.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw erreur("Le seuil accepte au maximum deux décimales.");
        }
        if (seuilValide.precision() > 19) {
            throw erreur("Le seuil est trop élevé.");
        }

        EtatCaisse etat = caisses.obtenir(sessionId);
        if (etat.ouverte()) {
            return new Controle(etat.id(), "EN_ATTENTE_CLOTURE", false, null,
                    seuilValide, "La caisse est ouverte : aucun écart de clôture n'est encore disponible.");
        }
        if (etat.ecart() == null) {
            throw new IllegalStateException("Écart absent pour une caisse clôturée.");
        }
        boolean aVerifier = etat.ecart().abs().compareTo(seuilValide) > 0;
        return new Controle(etat.id(), aVerifier ? "A_VERIFIER" : "SOUS_SEUIL",
                aVerifier, etat.ecart(), seuilValide,
                aVerifier
                        ? "L'écart absolu dépasse le seuil : vérifier le comptage et les opérations."
                        : "L'écart absolu ne dépasse pas le seuil demandé.");
    }

    private ResponseStatusException erreur(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
