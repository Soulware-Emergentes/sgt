package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when a field sheet is approved while its scan no longer matches the fingerprint taken when it was submitted. */
public final class AlteredScanException extends BusinessRuleViolationException {

    public AlteredScanException(FieldSheetId id) {
        super(id.value());
    }
}
