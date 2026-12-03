package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when an anchor batch has no id. */
public final class MissingAnchorBatchIdException extends BusinessRuleViolationException {

    public MissingAnchorBatchIdException() {
        super();
    }
}
