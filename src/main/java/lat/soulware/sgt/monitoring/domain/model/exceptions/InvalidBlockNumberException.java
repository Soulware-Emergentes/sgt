package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when a confirmed anchoring names a negative block number. */
public final class InvalidBlockNumberException extends BusinessRuleViolationException {

    public InvalidBlockNumberException(long rejected) {
        super(rejected);
    }
}
