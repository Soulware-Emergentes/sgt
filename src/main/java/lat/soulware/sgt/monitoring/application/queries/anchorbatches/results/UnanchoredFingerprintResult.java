package lat.soulware.sgt.monitoring.application.queries.anchorbatches.results;

import java.util.UUID;

import lat.soulware.sgt.shared.application.queries.results.QueryResult;

/**
 * A field sheet's scan fingerprint no batch anchored yet.
 *
 * @param fieldSheetId the field sheet
 * @param fingerprint  its scan's fingerprint, taken as it was submitted
 */
public record UnanchoredFingerprintResult(UUID fieldSheetId, String fingerprint) implements QueryResult {
}
