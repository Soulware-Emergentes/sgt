package lat.soulware.sgt.monitoring.domain.services;

import java.util.Optional;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorTransaction;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoringProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.shared.domain.services.DomainService;

/**
 * The public blockchain field sheets' fingerprints are anchored on, through sgt's own account on it.
 * What a transaction records there can be read by anyone and changed by no one, sgt included.
 */
public interface Blockchain extends DomainService {

    /**
     * Sends a transaction from sgt's account recording the root, without waiting for it to be mined.
     *
     * @param root the root to record
     * @return the transaction sent
     */
    AnchorTransaction anchor(FingerprintRoot root);

    /**
     * @param transaction a transaction sgt sent
     * @return whether it is still waiting to be mined, was mined, or was reverted; empty when the chain
     *         does not know it, which it may not yet, or no longer once dropped
     */
    Optional<AnchoringProgress> progressOf(AnchorTransaction transaction);

    /**
     * @param transaction a transaction sgt sent
     * @return the root it recorded once mined, empty when it is not on the chain, failed, or was not
     *         sent from sgt's account
     */
    Optional<FingerprintRoot> rootRecordedBy(AnchorTransaction transaction);
}
