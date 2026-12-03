package lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses;

/**
 * Whether a field sheet's scan is still the one submitted, and whether the chain vouches for it.
 *
 * @param recordedFingerprint the SHA-256 fingerprint taken as it was submitted, null when it was
 *                            submitted before scans were fingerprinted
 * @param currentFingerprint  the SHA-256 fingerprint the scan has now
 * @param scanIntact          whether both fingerprints match, null when none was recorded
 * @param anchoring           the anchoring of the recorded fingerprint, null until a batch anchors it
 * @param anchorVerified      once the anchoring is CONFIRMED, whether the transaction on the chain
 *                            vouches for the recorded fingerprint; null until then
 */
public record ScanIntegrityResponse(
    String recordedFingerprint,
    String currentFingerprint,
    Boolean scanIntact,
    AnchoringResponse anchoring,
    Boolean anchorVerified
) {
}
