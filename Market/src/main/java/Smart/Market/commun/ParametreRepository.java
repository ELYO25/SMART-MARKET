package Smart.Market.commun;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;
public interface ParametreRepository extends Repository<Parametre, String> {
    Optional<Parametre> findById(String cle);
    List<Parametre> findAllByOrderByCleAsc();
    Parametre save(Parametre parametre);
}