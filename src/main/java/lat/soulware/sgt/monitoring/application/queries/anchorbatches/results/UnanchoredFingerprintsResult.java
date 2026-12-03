package lat.soulware.sgt.monitoring.application.queries.anchorbatches.results;

import java.util.List;

import lat.soulware.sgt.shared.application.queries.results.QueryResult;

/**
 * The scan fingerprints no batch anchored yet.
 *
 * @param fingerprints the fingerprints, oldest submission first
 */
public record UnanchoredFingerprintsResult(List<UnanchoredFingerprintResult> fingerprints) implements QueryResult {

    public UnanchoredFingerprintsResult {
        fingerprints = List.copyOf(fingerprints);
    }
}
