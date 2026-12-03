package lat.soulware.sgt.monitoring.domain.services;

import java.util.List;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.shared.domain.services.DomainService;

/**
 * The Merkle tree over a batch of scan fingerprints, whose root stands for the whole batch: changing,
 * adding, removing or reordering any fingerprint changes the root.
 */
public interface FingerprintTree extends DomainService {

    /**
     * @param fingerprints the batch's fingerprints, in order, at least one
     * @return the root of the tree over them
     */
    FingerprintRoot rootOf(List<ScanFingerprint> fingerprints);
}
