package lat.soulware.sgt.monitoring.application.queries.anchorbatches;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lat.soulware.sgt.monitoring.application.queries.anchorbatches.criteria.UnanchoredFingerprints;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.projections.UnanchoredFingerprintProjection;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.results.UnanchoredFingerprintsResult;
import lat.soulware.sgt.shared.application.queries.QueryService;

/** Answers the reads about anchoring field sheets' scan fingerprints. */
@Service
@Transactional(readOnly = true)
public class AnchorBatchQueryService implements QueryService {

    private final UnanchoredFingerprintProjection unanchoredFingerprintProjection;

    public AnchorBatchQueryService(UnanchoredFingerprintProjection unanchoredFingerprintProjection) {
        this.unanchoredFingerprintProjection = unanchoredFingerprintProjection;
    }

    public UnanchoredFingerprintsResult unanchored(UnanchoredFingerprints criteria) {
        return this.unanchoredFingerprintProjection.findUnanchored(criteria);
    }
}
