package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when a field sheet's reading is recorded without the reading itself. */
public final class MissingReadingException extends BusinessRuleViolationException {

    public MissingReadingException() {
        super();
    }
}
