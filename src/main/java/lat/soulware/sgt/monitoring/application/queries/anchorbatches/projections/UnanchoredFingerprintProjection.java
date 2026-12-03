package lat.soulware.sgt.monitoring.application.queries.anchorbatches.projections;

import lat.soulware.sgt.monitoring.application.queries.anchorbatches.criteria.UnanchoredFingerprints;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.results.UnanchoredFingerprintsResult;
import lat.soulware.sgt.shared.application.queries.projections.Projection;

/** The scan fingerprints the read store holds that no batch anchored yet. */
public interface UnanchoredFingerprintProjection extends Projection {

    /**
     * @param criteria how many to read at most
     * @return the fingerprints of field sheets no batch anchored, nor is anchoring; one anchored only by
     *         batches that failed is anchored by none
     */
    UnanchoredFingerprintsResult findUnanchored(UnanchoredFingerprints criteria);
}
