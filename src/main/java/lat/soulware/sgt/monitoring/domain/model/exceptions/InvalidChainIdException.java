package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when an anchor transaction names a chain id that is not positive. */
public final class InvalidChainIdException extends BusinessRuleViolationException {

    public InvalidChainIdException(long rejected) {
        super(rejected);
    }
}
