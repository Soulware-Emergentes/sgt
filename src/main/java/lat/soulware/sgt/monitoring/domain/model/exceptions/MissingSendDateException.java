package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when an anchor batch is sent without the moment it was sent. */
public final class MissingSendDateException extends BusinessRuleViolationException {

    public MissingSendDateException() {
        super();
    }
}
