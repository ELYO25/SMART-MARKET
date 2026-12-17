package Smart.Market.catalogue;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface ConditionnementRepository extends Repository<Conditionnement, UUID> {

    Optional<Conditionnement> findById(UUID id);

    Optional<Conditionnement> findByArticle_IdAndNomNormalise(
            UUID articleId,
            String nomNormalise);

    Page<Conditionnement> findByArticle_IdOrderByNomNormaliseAscIdAsc(
            UUID articleId,
            Pageable page);
}