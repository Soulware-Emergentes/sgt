package lat.soulware.sgt.monitoring.domain.model.events;

import java.time.Instant;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.shared.domain.model.events.DomainEvent;
import lat.soulware.sgt.shared.domain.model.events.EmittedBy;

/**
 * An attempt at reading a field sheet's scan started: poi accepted its delivery, the last attempt
 * failed and another is due, or someone started a failed reading again.
 *
 * @param fieldSheetId the field sheet being read
 * @param scanKey      where its scanned PDF sits
 * @param occurredOn   when the attempt started
 */
@EmittedBy("fieldsheets")
public record FieldSheetReadingStarted(FieldSheetId fieldSheetId, ScanKey scanKey, Instant occurredOn) implements DomainEvent {
}
