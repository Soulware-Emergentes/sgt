package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReadingProgress;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/**
 * Thrown when a field sheet's reading is requested while it is under way or done: only one never
 * requested or failed is started by hand.
 */
public final class ReadingNotRequestableException extends BusinessRuleViolationException {

    public ReadingNotRequestableException(FieldSheetId fieldSheetId, ReadingProgress progress) {
        super(fieldSheetId, progress);
    }
}
