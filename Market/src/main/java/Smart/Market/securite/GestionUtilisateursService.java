package Smart.Market.securite;

import Smart.Market.commun.JournalAudit;
import Smart.Market.commun.JournalAuditRepository;
import jakarta.persistence.EntityManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestionUtilisateursService {

    private static final Set<String> ROLES_AUTORISES =
            Set.of("ADMIN", "COMPTABLE", "CAISSIERE");

    private final EntityManager entityManager;
    private final UtilisateurRepository utilisateurRepository;
    private final UtilisateurService utilisateurService;
    private final JournalAuditRepository journalAuditRepository;

    public GestionUtilisateursService(
            EntityManager entityManager,
            UtilisateurRepository utilisateurRepository,
            UtilisateurService utilisateurService,
            JournalAuditRepository journalAuditRepository) {
        this.entityManager = entityManager;
        this.utilisateurRepository = utilisateurRepository;
        this.utilisateurService = utilisateurService;
        this.journalAuditRepository = journalAuditRepository;
    }

    public record UtilisateurDto(
            UUID id,
            String identifiant,
            boolean actif,
            List<String> roles) {
    }

    public record PageUtilisateurs(
            List<UtilisateurDto> utilisateurs,
            int page,
            int taille,
            long total) {
    }

    @Transactional(readOnly = true)
    public PageUtilisateurs lister(int page, int taille) {
        long debut = (long) page * taille;

        if (page < 0 || taille < 1 || taille > 100 || debut > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Pagination invalide.");
        }

        List<Utilisateur> utilisateurs = entityManager.createQuery(
                        "select u from Utilisateur u order by u.identifiant",
                        Utilisateur.class)
                .setFirstResult((int) debut)
                .setMaxResults(taille)
                .getResultList();

        long total = entityManager.createQuery(
                        "select count(u) from Utilisateur u", Long.class)
                .getSingleResult();

        return new PageUtilisateurs(
                utilisateurs.stream().map(this::dto).toList(),
                page,
                taille,
                total);
    }

    @Transactional
    public UtilisateurDto creer(
            String identifiant,
            String motDePasse,
            String nomRole,
            String acteur) {
        Role role = obtenirRole(nomRole);

        Utilisateur utilisateur =
                utilisateurService.creerUtilisateur(identifiant, motDePasse);
        utilisateur.ajouterRole(role);

        entityManager.flush();
        enregistrerAudit(acteur, "CREATION_UTILISATEUR", utilisateur,
                "Rôle attribué : " + role.getNom());

        return dto(utilisateur);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public UtilisateurDto modifierRole(UUID id, String nomRole, String acteur) {
        Utilisateur utilisateur = trouver(id);

        if (utilisateur.getIdentifiant().equals(acteur)) {
            throw new IllegalArgumentException(
                    "Tu ne peux pas modifier ton propre rôle.");
        }

        Role nouveauRole = obtenirRole(nomRole);

        if (utilisateur.isActif()
                && estAdministrateur(utilisateur)
                && !"ADMIN".equals(nouveauRole.getNom())) {
            verifierAutreAdministrateur();
        }

        for (Role ancienRole : new ArrayList<>(utilisateur.getRoles())) {
            utilisateur.retirerRole(ancienRole);
        }

        utilisateur.ajouterRole(nouveauRole);
        enregistrerAudit(acteur, "MODIFICATION_ROLE", utilisateur,
                "Nouveau rôle : " + nouveauRole.getNom());

        entityManager.flush();
        return dto(utilisateur);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public UtilisateurDto modifierStatut(UUID id, Boolean actif, String acteur) {
        if (actif == null) {
            throw new IllegalArgumentException("Le statut actif est obligatoire.");
        }

        Utilisateur utilisateur = trouver(id);

        if (utilisateur.isActif() == actif) {
            return dto(utilisateur);
        }

        if (!actif) {
            if (utilisateur.getIdentifiant().equals(acteur)) {
                throw new IllegalArgumentException(
                        "Tu ne peux pas désactiver ton propre compte.");
            }

            if (utilisateur.isActif() && estAdministrateur(utilisateur)) {
                verifierAutreAdministrateur();
            }

            utilisateur.desactiver();
        } else {
            utilisateur.activer();
        }

        enregistrerAudit(acteur, "MODIFICATION_STATUT", utilisateur,
                actif ? "Compte activé" : "Compte désactivé");

        entityManager.flush();
        return dto(utilisateur);
    }

    private Utilisateur trouver(UUID id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilisateur introuvable."));
    }

    private Role obtenirRole(String nomRole) {
        if (nomRole == null || nomRole.isBlank()) {
            throw new IllegalArgumentException("Le rôle est obligatoire.");
        }

        String nom = nomRole.trim().toUpperCase(Locale.ROOT);

        if (!ROLES_AUTORISES.contains(nom)) {
            throw new IllegalArgumentException("Rôle inconnu.");
        }

        List<Role> resultats = entityManager.createQuery(
                        "select r from Role r where r.nom = :nom", Role.class)
                .setParameter("nom", nom)
                .setMaxResults(1)
                .getResultList();

        Role role;

        if (resultats.isEmpty()) {
            if ("ADMIN".equals(nom)) {
                throw new IllegalStateException(
                        "Le rôle administrateur n'a pas été initialisé.");
            }

            role = new Role(nom);
            entityManager.persist(role);
        } else {
            role = resultats.get(0);
        }

        boolean permissionAdmin = role.getPermissions().stream()
                .anyMatch(permission ->
                        "ADMINISTRATION".equals(permission.getCode()));

        if ("ADMIN".equals(nom) && !permissionAdmin) {
            throw new IllegalStateException(
                    "Le rôle administrateur ne possède pas sa permission.");
        }

        if (!"ADMIN".equals(nom) && permissionAdmin) {
            throw new IllegalStateException(
                    "Ce rôle possède une permission administrateur inattendue.");
        }

        return role;
    }

    private boolean estAdministrateur(Utilisateur utilisateur) {
        return utilisateur.getRoles().stream()
                .anyMatch(role -> "ADMIN".equals(role.getNom()));
    }

    private void verifierAutreAdministrateur() {
        long nombre = entityManager.createQuery(
                        "select count(distinct u) from Utilisateur u "
                                + "join u.roles r "
                                + "where r.nom = :role and u.actif = true",
                        Long.class)
                .setParameter("role", "ADMIN")
                .getSingleResult();

        if (nombre <= 1) {
            throw new IllegalArgumentException(
                    "Le dernier administrateur actif doit être conservé.");
        }
    }

    private void enregistrerAudit(
            String acteur,
            String action,
            Utilisateur utilisateur,
            String details) {
        journalAuditRepository.save(new JournalAudit(
                acteur,
                action,
                "Utilisateur",
                utilisateur.getId().toString(),
                details));
    }

    private UtilisateurDto dto(Utilisateur utilisateur) {
        return new UtilisateurDto(
                utilisateur.getId(),
                utilisateur.getIdentifiant(),
                utilisateur.isActif(),
                utilisateur.getRoles().stream()
                        .map(Role::getNom)
                        .sorted()
                        .toList());
    }
}