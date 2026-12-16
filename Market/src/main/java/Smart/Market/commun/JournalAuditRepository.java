package Smart.Market.commun;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;
public interface JournalAuditRepository extends Repository<JournalAudit, UUID> {
    JournalAudit save(JournalAudit entree);
    List<JournalAudit> findAllByOrderByCreeLeDesc(Pageable pageable);
    List<JournalAudit> findAllByTypeEntiteAndIdentifiantEntiteOrderByCreeLeDesc(
            String typeEntite,
            String identifiantEntite,
            Pageable pageable);
}