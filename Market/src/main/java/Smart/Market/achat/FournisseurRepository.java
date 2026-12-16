package Smart.Market.achat;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface FournisseurRepository extends Repository<Fournisseur, UUID> {

    Optional<Fournisseur> findById(UUID id);

    Optional<Fournisseur> findByNomNormalise(String nomNormalise);

    Page<Fournisseur> findAllByOrderByNomAsc(Pageable pageable);

    Fournisseur save(Fournisseur fournisseur);
}