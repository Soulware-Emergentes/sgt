package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when a fingerprint is required and none is given. */
public final class MissingScanFingerprintException extends BusinessRuleViolationException {

    public MissingScanFingerprintException() {
        super();
    }
}
