package lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent;

import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.shared.application.commands.intent.CommandIntent;

/**
 * Start a field sheet's reading by hand: one that failed, or one never requested.
 *
 * @param fieldSheetId the field sheet to read
 */
public record RequestFieldSheetReading(FieldSheetId fieldSheetId) implements CommandIntent {
}
