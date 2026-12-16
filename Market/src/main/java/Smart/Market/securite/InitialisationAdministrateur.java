package Smart.Market.securite;

import jakarta.persistence.EntityManager;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InitialisationAdministrateur implements ApplicationRunner {

    private static final Logger LOG =
            LoggerFactory.getLogger(InitialisationAdministrateur.class);

    private final EntityManager entityManager;
    private final UtilisateurService utilisateurService;

    public InitialisationAdministrateur(
            EntityManager entityManager,
            UtilisateurService utilisateurService) {
        this.entityManager = entityManager;
        this.utilisateurService = utilisateurService;
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void run(ApplicationArguments arguments) {
        String identifiant = System.getenv("SMART_ADMIN_IDENTIFIANT");
        String motDePasse = System.getenv("SMART_ADMIN_MOT_DE_PASSE");

        if (identifiant == null && motDePasse == null) {
            return;
        }

        if (identifiant == null || identifiant.isBlank()
                || motDePasse == null || motDePasse.isBlank()) {
            throw new IllegalStateException(
                    "Les deux variables SMART_ADMIN_IDENTIFIANT et "
                            + "SMART_ADMIN_MOT_DE_PASSE sont nécessaires.");
        }

        Long nombreUtilisateurs = entityManager.createQuery(
                        "select count(u) from Utilisateur u", Long.class)
                .getSingleResult();

        if (nombreUtilisateurs > 0) {
            LOG.warn("Initialisation ignorée : des utilisateurs existent déjà. "
                    + "Retirez les variables d'initialisation.");
            return;
        }

        List<Permission> permissions = entityManager.createQuery(
                        "select p from Permission p where p.code = :code",
                        Permission.class)
                .setParameter("code", "ADMINISTRATION")
                .setMaxResults(1)
                .getResultList();

        Permission permission;
        if (permissions.isEmpty()) {
            permission = new Permission("ADMINISTRATION", "Administration du magasin");
            entityManager.persist(permission);
        } else {
            permission = permissions.get(0);
        }

        List<Role> roles = entityManager.createQuery(
                        "select r from Role r where r.nom = :nom", Role.class)
                .setParameter("nom", "ADMIN")
                .setMaxResults(1)
                .getResultList();

        Role role;
        if (roles.isEmpty()) {
            role = new Role("ADMIN");
            entityManager.persist(role);
        } else {
            role = roles.get(0);
        }

        role.ajouterPermission(permission);

        Utilisateur administrateur =
                utilisateurService.creerUtilisateur(identifiant, motDePasse);
        administrateur.ajouterRole(role);

        LOG.info("Premier administrateur créé. Retirez les variables d'initialisation.");
    }
}