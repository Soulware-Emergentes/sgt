package lat.soulware.sgt.monitoring.application.queries.anchorbatches.criteria;

import lat.soulware.sgt.shared.application.queries.criteria.QueryCriteria;

/**
 * The scan fingerprints no batch anchored yet, nor is anchoring, oldest submission first.
 *
 * @param limit how many to return at most
 */
public record UnanchoredFingerprints(int limit) implements QueryCriteria {
}
