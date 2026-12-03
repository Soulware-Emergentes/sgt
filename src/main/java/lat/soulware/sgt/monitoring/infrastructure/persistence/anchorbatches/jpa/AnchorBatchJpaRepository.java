package lat.soulware.sgt.monitoring.infrastructure.persistence.anchorbatches.jpa;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** The Spring Data delegate behind {@code JpaAnchorBatchRepositoryAdapter}. */
public interface AnchorBatchJpaRepository extends JpaRepository<AnchorBatchEntity, UUID> {

    List<AnchorBatchEntity> findByStatus(String status);
}
