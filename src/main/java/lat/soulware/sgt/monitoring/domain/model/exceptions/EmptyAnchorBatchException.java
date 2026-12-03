package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when an anchor batch is sent with no fingerprint to anchor. */
public final class EmptyAnchorBatchException extends BusinessRuleViolationException {

    public EmptyAnchorBatchException() {
        super();
    }
}
