package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when a confirmed anchoring does not say when its block was mined. */
public final class MissingMiningDateException extends BusinessRuleViolationException {

    public MissingMiningDateException() {
        super();
    }
}
