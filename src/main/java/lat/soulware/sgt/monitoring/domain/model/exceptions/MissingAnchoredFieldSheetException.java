package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when an anchored fingerprint names no field sheet. */
public final class MissingAnchoredFieldSheetException extends BusinessRuleViolationException {

    public MissingAnchoredFieldSheetException() {
        super();
    }
}
