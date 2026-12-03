package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import java.time.Instant;

import lat.soulware.sgt.monitoring.domain.model.exceptions.InvalidBlockNumberException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingMiningDateException;
import lat.soulware.sgt.shared.domain.model.valueobjects.HoldsNoInvariants;
import lat.soulware.sgt.shared.domain.model.valueobjects.ValueObject;

/**
 * Where the transaction anchoring a batch stands on the blockchain, each stage carrying only what it
 * has. A sent transaction is either mined into a block, which confirms the batch, or fails, which
 * leaves its fingerprints to be anchored again by another batch.
 */
public sealed interface AnchoringProgress extends ValueObject
    permits AnchoringProgress.Sent, AnchoringProgress.Confirmed, AnchoringProgress.Failed {

    /** Sent, and not mined yet. */
    @HoldsNoInvariants
    record Sent() implements AnchoringProgress {
    }

    /**
     * Mined into a block: the batch's root is on the chain from then on.
     *
     * @param blockNumber the block it was mined into, not negative
     * @param minedAt     when that block was mined
     */
    record Confirmed(long blockNumber, Instant minedAt) implements AnchoringProgress {

        public Confirmed {
            if (blockNumber < 0) {
                throw new InvalidBlockNumberException(blockNumber);
            }
            if (minedAt == null) {
                throw new MissingMiningDateException();
            }
        }
    }

    /** Reverted, or dropped by the chain before being mined: nothing was anchored. */
    @HoldsNoInvariants
    record Failed() implements AnchoringProgress {
    }
}
