package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when an anchor batch is given no progress. */
public final class MissingAnchoringProgressException extends BusinessRuleViolationException {

    public MissingAnchoringProgressException() {
        super();
    }
}
