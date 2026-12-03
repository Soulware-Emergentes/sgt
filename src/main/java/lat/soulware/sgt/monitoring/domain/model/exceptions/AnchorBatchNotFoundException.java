package lat.soulware.sgt.monitoring.domain.model.exceptions;

import java.util.Collection;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorBatchId;
import lat.soulware.sgt.shared.domain.model.exceptions.EntityNotFoundException;

/** Thrown when no anchor batch carries the requested identity. */
public final class AnchorBatchNotFoundException extends EntityNotFoundException {

    /**
     * @param missing the identities that matched nothing
     */
    public AnchorBatchNotFoundException(Collection<AnchorBatchId> missing) {
        super(missing);
    }
}
