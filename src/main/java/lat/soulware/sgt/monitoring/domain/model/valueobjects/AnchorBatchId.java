package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import java.util.UUID;

import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingAnchorBatchIdException;
import lat.soulware.sgt.shared.domain.model.valueobjects.AggregateId;

/**
 * Identity of an {@link lat.soulware.sgt.monitoring.domain.model.aggregates.AnchorBatch}.
 *
 * @param value the underlying key, never null
 */
public record AnchorBatchId(UUID value) implements AggregateId<UUID> {

    public AnchorBatchId {
        if (value == null) {
            throw new MissingAnchorBatchIdException();
        }
    }
}
