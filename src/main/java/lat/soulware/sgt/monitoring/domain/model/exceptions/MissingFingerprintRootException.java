package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when an anchor batch is sent without the root of its fingerprints. */
public final class MissingFingerprintRootException extends BusinessRuleViolationException {

    public MissingFingerprintRootException() {
        super();
    }
}
