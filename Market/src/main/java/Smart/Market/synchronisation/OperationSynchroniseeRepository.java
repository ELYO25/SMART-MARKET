package Smart.Market.synchronisation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OperationSynchroniseeRepository
        extends JpaRepository<OperationSynchronisee, UUID> {
}