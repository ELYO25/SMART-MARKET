package Smart.Market.achat;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AchatService {

    private final FournisseurRepository fournisseurRepository;
    private final JournalAuditRepository journalAuditRepository;
    private final EntityManager entityManager;

    public AchatService(
            FournisseurRepository fournisseurRepository,
            JournalAuditRepository journalAuditRepository,
            EntityManager entityManager) {
        this.fournisseurRepository = fournisseurRepository;
        this.journalAuditRepository = journalAuditRepository;
        this.entityManager = entityManager;
    }

    public record DemandeFournisseur(
            String nom,
            String telephone,
            String email,
            String adresse,
            Integer delaiLivraisonJours,
            BigDecimal montantMinimumCommande,
            Boolean actif,
            Long version) {
    }

    public record FournisseurDto(
            UUID id,
            long version,
            String nom,
            String telephone,
            String email,
            String adresse,
            Integer delaiLivraisonJours,
            BigDecimal montantMinimumCommande,
            boolean actif) {
    }

    public record PageFournisseurs(
            List<FournisseurDto> fournisseurs,
            int page,
            int taille,
            long total) {
    }

    @Transactional
    public FournisseurDto creerFournisseur(
            DemandeFournisseur demande,
            String auteur) {
        if (demande == null) {
            throw new IllegalArgumentException("La demande est obligatoire.");
        }

        if (demande.version() != null) {
            throw new IllegalArgumentException(
                    "La version ne doit pas être fournie à la création.");
        }

        DonneesFournisseur donnees = verifier(demande, null);
        boolean actif = demande.actif() == null || demande.actif();

        Fournisseur fournisseur = new Fournisseur(
                donnees.nom(),
                donnees.nomNormalise(),
                donnees.telephone(),
                donnees.email(),
                donnees.adresse(),
                donnees.delaiLivraisonJours(),
                donnees.montantMinimumCommande(),
                actif);

        fournisseurRepository.save(fournisseur);
        entityManager.flush();

        enregistrerAudit(auteur, "CREATION_FOURNISSEUR", fournisseur);
        return dto(fournisseur);
    }

    @Transactional
    public FournisseurDto modifierFournisseur(
            UUID id,
            DemandeFournisseur demande,
            String auteur) {
        if (demande == null) {
            throw new IllegalArgumentException("La demande est obligatoire.");
        }

        Fournisseur fournisseur = trouver(id);

        if (demande.version() == null
                || demande.version().longValue() != fournisseur.getVersion()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le fournisseur a changé. Recharge les données.");
        }

        if (demande.actif() == null) {
            throw new IllegalArgumentException("Le statut actif est obligatoire.");
        }

        DonneesFournisseur donnees = verifier(demande, id);

        fournisseur.appliquer(
                donnees.nom(),
                donnees.nomNormalise(),
                donnees.telephone(),
                donnees.email(),
                donnees.adresse(),
                donnees.delaiLivraisonJours(),
                donnees.montantMinimumCommande(),
                demande.actif());

        entityManager.flush();

        enregistrerAudit(auteur, "MODIFICATION_FOURNISSEUR", fournisseur);
        return dto(fournisseur);
    }

    @Transactional(readOnly = true)
    public FournisseurDto obtenirFournisseur(UUID id) {
        return dto(trouver(id));
    }

    @Transactional(readOnly = true)
    public PageFournisseurs listerFournisseurs(int page, int taille) {
        if (page < 0 || taille < 1 || taille > 100
                || (long) page * taille > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Pagination invalide.");
        }

        Page<Fournisseur> resultat =
                fournisseurRepository.findAllByOrderByNomAsc(
                        PageRequest.of(page, taille));

        return new PageFournisseurs(
                resultat.getContent().stream().map(this::dto).toList(),
                resultat.getNumber(),
                resultat.getSize(),
                resultat.getTotalElements());
    }

    private Fournisseur trouver(UUID id) {
        return fournisseurRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Fournisseur introuvable."));
    }

    private DonneesFournisseur verifier(DemandeFournisseur demande, UUID id) {
        String nom = texteObligatoire(demande.nom(), "Le nom", 150);
        String nomNormalise = nom.toLowerCase(Locale.ROOT);

        if (nomNormalise.length() > 150) {
            throw new IllegalArgumentException("Le nom est trop long.");
        }

        fournisseurRepository.findByNomNormalise(nomNormalise)
                .filter(autre -> !autre.getId().equals(id))
                .ifPresent(autre -> {
                    throw new IllegalArgumentException(
                            "Un fournisseur porte déjà ce nom.");
                });

        String telephone = texteFacultatif(demande.telephone(), "Le téléphone", 40);
        String email = texteFacultatif(demande.email(), "L'email", 254);
        String adresse = texteFacultatif(demande.adresse(), "L'adresse", 500);

        Integer delai = demande.delaiLivraisonJours();
        if (delai != null && delai < 0) {
            throw new IllegalArgumentException(
                    "Le délai de livraison ne peut pas être négatif.");
        }

        BigDecimal montant = montantFacultatif(demande.montantMinimumCommande());

        return new DonneesFournisseur(
                nom, nomNormalise, telephone, email, adresse, delai, montant);
    }

    private String texteObligatoire(String valeur, String nom, int maximum) {
        if (valeur == null || valeur.isBlank() || valeur.trim().length() > maximum) {
            throw new IllegalArgumentException(
                    nom + " doit contenir entre 1 et " + maximum + " caractères.");
        }
        return valeur.trim();
    }

    private String texteFacultatif(String valeur, String nom, int maximum) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }

        String resultat = valeur.trim();

        if (resultat.length() > maximum) {
            throw new IllegalArgumentException(
                    nom + " ne peut pas dépasser " + maximum + " caractères.");
        }

        return resultat;
    }

    private BigDecimal montantFacultatif(BigDecimal valeur) {
        if (valeur == null) {
            return null;
        }

        if (valeur.signum() < 0) {
            throw new IllegalArgumentException(
                    "Le montant minimum ne peut pas être négatif.");
        }

        try {
            BigDecimal resultat = valeur.setScale(2, RoundingMode.UNNECESSARY);

            if (resultat.precision() > 19) {
                throw new IllegalArgumentException("Le montant minimum est trop élevé.");
            }

            return resultat;
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "Le montant minimum ne peut pas avoir plus de deux décimales.",
                    exception);
        }
    }

    private void enregistrerAudit(
            String auteur,
            String action,
            Fournisseur fournisseur) {
        journalAuditRepository.save(new JournalAudit(
                auteur,
                action,
                "Fournisseur",
                fournisseur.getId().toString(),
                "Fiche fournisseur : " + fournisseur.getNom()));
    }

    private FournisseurDto dto(Fournisseur fournisseur) {
        return new FournisseurDto(
                fournisseur.getId(),
                fournisseur.getVersion(),
                fournisseur.getNom(),
                fournisseur.getTelephone(),
                fournisseur.getEmail(),
                fournisseur.getAdresse(),
                fournisseur.getDelaiLivraisonJours(),
                fournisseur.getMontantMinimumCommande(),
                fournisseur.isActif());
    }

    private record DonneesFournisseur(
            String nom,
            String nomNormalise,
            String telephone,
            String email,
            String adresse,
            Integer delaiLivraisonJours,
            BigDecimal montantMinimumCommande) {
    }
}