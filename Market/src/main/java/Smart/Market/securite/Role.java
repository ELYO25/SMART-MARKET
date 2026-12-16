package Smart.Market.securite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "role_securite")
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String nom;

    @ManyToMany
    @JoinTable(
            name = "role_permission",
            joinColumns = @JoinColumn(name = "role_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id")
    )
    private Set<Permission> permissions = new HashSet<>();

    protected Role() {
    }

    public Role(String nom) {
        this.nom = Objects.requireNonNull(nom, "Le nom du rôle est obligatoire.").trim();
        if (this.nom.isEmpty()) {
            throw new IllegalArgumentException("Le nom du rôle est obligatoire.");
        }
    }

    public void ajouterPermission(Permission permission) {
        permissions.add(Objects.requireNonNull(permission));
    }

    public void retirerPermission(Permission permission) {
        permissions.remove(permission);
    }

    public UUID getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public Set<Permission> getPermissions() {
        return Collections.unmodifiableSet(permissions);
    }
}