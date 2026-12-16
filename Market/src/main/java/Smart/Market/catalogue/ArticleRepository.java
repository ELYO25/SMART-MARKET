package Smart.Market.catalogue;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ArticleRepository extends Repository<Article, UUID> {

    Optional<Article> findById(UUID id);

    Optional<Article> findByReference(String reference);

    Page<Article> findAll(Pageable pageable);

    Article save(Article article);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Article a where a.id = :id")
    Optional<Article> verrouillerParId(@Param("id") UUID id);
    @Query("select a from Article a join a.codesBarres code where code = :code")
    Optional<Article> trouverParCodeBarres(@Param("code") String code);
}