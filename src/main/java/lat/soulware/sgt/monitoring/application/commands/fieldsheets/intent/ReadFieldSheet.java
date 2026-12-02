package lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.shared.application.commands.intent.CommandIntent;

/**
 * Read what a delivered field sheet's scan says, and record it as the suggestion its reviewer starts
 * from.
 *
 * @param fieldSheetId the delivered field sheet
 * @param scanKey      where its scanned PDF sits
 */
public record ReadFieldSheet(FieldSheetId fieldSheetId, ScanKey scanKey) implements CommandIntent {
}
