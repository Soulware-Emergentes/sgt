package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when a reading under way counts no attempt. */
public final class InvalidReadingAttemptsException extends BusinessRuleViolationException {

    public InvalidReadingAttemptsException(int attempts) {
        super(attempts);
    }
}
