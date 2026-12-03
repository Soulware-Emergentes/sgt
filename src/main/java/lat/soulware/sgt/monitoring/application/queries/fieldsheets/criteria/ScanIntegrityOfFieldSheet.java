package lat.soulware.sgt.monitoring.application.queries.fieldsheets.criteria;

import java.util.UUID;

import lat.soulware.sgt.shared.application.queries.criteria.QueryCriteria;

/**
 * Whether one field sheet's scan is still the one submitted, and its fingerprint the one anchored.
 *
 * @param fieldSheetId the field sheet's identity
 */
public record ScanIntegrityOfFieldSheet(UUID fieldSheetId) implements QueryCriteria {
}
