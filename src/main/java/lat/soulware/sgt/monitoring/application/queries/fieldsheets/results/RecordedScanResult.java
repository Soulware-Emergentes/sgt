package lat.soulware.sgt.monitoring.application.queries.fieldsheets.results;

import java.util.List;

import lat.soulware.sgt.shared.application.queries.results.QueryResult;

/**
 * What sgt recorded about a field sheet's scan, to check it against the scan and the chain.
 *
 * @param scanKey             where the scanned PDF sits
 * @param scanFingerprint     the fingerprint taken as it was submitted, null when submitted before
 *                            scans were fingerprinted
 * @param anchoredFingerprint the fingerprint its batch anchored for it, null when none did
 * @param batchRoot           the root its batch recorded, null when no batch anchored it
 * @param batchFingerprints   every fingerprint its batch anchored, in order, empty when none did
 * @param anchoring           the anchoring by its batch, null when no batch anchored it
 */
public record RecordedScanResult(
    String scanKey,
    String scanFingerprint,
    String anchoredFingerprint,
    String batchRoot,
    List<String> batchFingerprints,
    AnchoringResult anchoring
) implements QueryResult {

    public RecordedScanResult {
        batchFingerprints = List.copyOf(batchFingerprints);
    }
}
