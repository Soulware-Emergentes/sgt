package lat.soulware.sgt.monitoring.domain.repositories;

import java.util.List;

import lat.soulware.sgt.monitoring.domain.model.aggregates.AnchorBatch;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorBatchId;
import lat.soulware.sgt.shared.domain.repositories.DomainRepository;

/** Stores {@link AnchorBatch} aggregates. */
public interface AnchorBatchRepository extends DomainRepository<AnchorBatch, AnchorBatchId> {

    /** @return the batches whose transaction was sent and not mined yet */
    List<AnchorBatch> findSent();
}
