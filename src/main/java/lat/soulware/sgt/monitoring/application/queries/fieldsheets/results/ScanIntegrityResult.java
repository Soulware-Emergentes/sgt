package lat.soulware.sgt.monitoring.application.queries.fieldsheets.results;

import lat.soulware.sgt.shared.application.queries.results.QueryResult;

/**
 * Whether a field sheet's scan is still the one submitted, and whether the chain vouches for it.
 *
 * @param recordedFingerprint the fingerprint taken as it was submitted, null when submitted before
 *                            scans were fingerprinted
 * @param currentFingerprint  the fingerprint the scan has now
 * @param scanIntact          whether both fingerprints match, null when none was recorded
 * @param anchoring           the anchoring of the recorded fingerprint, null when no batch anchored it
 * @param anchorVerified      once the anchoring is CONFIRMED, whether the transaction on the chain
 *                            records the root of the batch holding the recorded fingerprint, so
 *                            sgt's own record was not altered either; null until then
 */
public record ScanIntegrityResult(
    String recordedFingerprint,
    String currentFingerprint,
    Boolean scanIntact,
    AnchoringResult anchoring,
    Boolean anchorVerified
) implements QueryResult {
}
