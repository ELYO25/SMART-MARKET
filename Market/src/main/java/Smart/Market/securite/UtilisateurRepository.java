package Smart.Market.securite;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UtilisateurRepository extends Repository<Utilisateur, UUID> {

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<Utilisateur> findByIdentifiant(String identifiant);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Utilisateur u where u.identifiant = :identifiant")
    Optional<Utilisateur> trouverPourConnexion(@Param("identifiant") String identifiant);

    Optional<Utilisateur> findById(UUID id);

    Utilisateur save(Utilisateur utilisateur);

    boolean existsByIdentifiant(String identifiant);
}