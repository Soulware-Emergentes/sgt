package lat.soulware.sgt.monitoring.domain.model.exceptions;

import java.util.UUID;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when an anchor batch holds the same field sheet twice. */
public final class DuplicateAnchoredFieldSheetException extends BusinessRuleViolationException {

    public DuplicateAnchoredFieldSheetException(UUID fieldSheetId) {
        super(fieldSheetId);
    }
}
