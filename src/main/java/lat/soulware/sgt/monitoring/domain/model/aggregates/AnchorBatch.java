package lat.soulware.sgt.monitoring.domain.model.aggregates;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import lat.soulware.sgt.monitoring.domain.model.exceptions.DuplicateAnchoredFieldSheetException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.EmptyAnchorBatchException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingAnchorTransactionException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingAnchoringProgressException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingFingerprintRootException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingSendDateException;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorBatchId;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorTransaction;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoredFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoringProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.shared.domain.model.aggregates.AggregateRoot;
import lat.soulware.sgt.shared.domain.model.aggregates.PackagedAs;

/**
 * Field sheets' scan fingerprints anchored together on a blockchain, in one transaction recording the
 * root of the Merkle tree over them, in their order.
 *
 * <p>The transaction is what makes the fingerprints tamper-evident: a fingerprint changed in sgt's
 * database no longer leads to the root on the chain, which nobody can change. The batch keeps every
 * fingerprint it anchored so the root can be computed again and compared against the chain's.
 *
 * <p>A batch is sent with its transaction, then confirmed once the transaction is mined, or failed
 * when it is reverted or dropped, which leaves its field sheets to the next batch. Only a sent batch
 * moves on.
 */
@PackagedAs("anchorbatches")
public class AnchorBatch extends AggregateRoot<AnchorBatchId> {

    /** How long a transaction the chain does not know is waited for before it is taken as dropped. */
    public static final Duration DROP_AFTER = Duration.ofMinutes(10);

    private final AnchorBatchId id;
    private final List<AnchoredFingerprint> fingerprints;
    private final FingerprintRoot root;
    private final AnchorTransaction transaction;
    private final Instant sentAt;
    private AnchoringProgress progress;

    private AnchorBatch(
        AnchorBatchId id,
        List<AnchoredFingerprint> fingerprints,
        FingerprintRoot root,
        AnchorTransaction transaction,
        Instant sentAt,
        AnchoringProgress progress
    ) {
        if (fingerprints == null || fingerprints.isEmpty()) {
            throw new EmptyAnchorBatchException();
        }
        Set<FieldSheetId> fieldSheets = new HashSet<>();
        for (AnchoredFingerprint anchored : fingerprints) {
            boolean isRepeated = !fieldSheets.add(anchored.fieldSheetId());
            if (isRepeated) {
                throw new DuplicateAnchoredFieldSheetException(anchored.fieldSheetId().value());
            }
        }
        if (root == null) {
            throw new MissingFingerprintRootException();
        }
        if (transaction == null) {
            throw new MissingAnchorTransactionException();
        }
        if (sentAt == null) {
            throw new MissingSendDateException();
        }
        if (progress == null) {
            throw new MissingAnchoringProgressException();
        }
        this.id = id;
        this.fingerprints = List.copyOf(fingerprints);
        this.root = root;
        this.transaction = transaction;
        this.sentAt = sentAt;
        this.progress = progress;
    }

    /**
     * @param id           the batch's identity
     * @param fingerprints the fingerprints anchored, in the order the root was computed over, each
     *                     field sheet once
     * @param root         the root of the Merkle tree over them
     * @param transaction  the transaction sent to record the root
     * @param sentAt       when the transaction was sent
     * @return the batch, waiting for its transaction to be mined
     */
    public static AnchorBatch send(
        AnchorBatchId id,
        List<AnchoredFingerprint> fingerprints,
        FingerprintRoot root,
        AnchorTransaction transaction,
        Instant sentAt
    ) {
        return new AnchorBatch(id, fingerprints, root, transaction, sentAt, new AnchoringProgress.Sent());
    }

    /**
     * Rebuilds a batch already stored, in whatever stage it reached.
     *
     * @param id           the batch's identity
     * @param fingerprints the fingerprints anchored, in the order the root was computed over
     * @param root         the root of the Merkle tree over them
     * @param transaction  the transaction sent to record the root
     * @param sentAt       when the transaction was sent
     * @param progress     where the transaction stands
     * @return the batch as stored
     */
    public static AnchorBatch reconstitute(
        AnchorBatchId id,
        List<AnchoredFingerprint> fingerprints,
        FingerprintRoot root,
        AnchorTransaction transaction,
        Instant sentAt,
        AnchoringProgress progress
    ) {
        return new AnchorBatch(id, fingerprints, root, transaction, sentAt, progress);
    }

    /**
     * Records where the transaction stands on the chain. A batch already confirmed or failed is left
     * as it is, since the chain may be asked again.
     *
     * @param progress what the chain answered
     */
    public void recordProgress(AnchoringProgress progress) {
        if (progress == null) {
            throw new MissingAnchoringProgressException();
        }
        if (!(this.progress instanceof AnchoringProgress.Sent)) {
            return;
        }
        this.progress = progress;
    }

    /**
     * Records that the chain does not know the transaction. Right after it is sent, the node asked may
     * not have heard of it yet; once {@link #DROP_AFTER} passed, the chain dropped it and the batch
     * failed. A batch no longer sent is left as it is.
     *
     * @param now when the chain was asked
     */
    public void recordUnknownToChain(Instant now) {
        if (now == null) {
            throw new MissingSendDateException();
        }
        boolean isDropped = this.progress instanceof AnchoringProgress.Sent
            && now.isAfter(this.sentAt.plus(DROP_AFTER));
        if (isDropped) {
            this.progress = new AnchoringProgress.Failed();
        }
    }

    @Override
    public AnchorBatchId getId() {
        return this.id;
    }

    /** @return the fingerprints anchored, in the order the root was computed over, unmodifiable */
    public List<AnchoredFingerprint> getFingerprints() {
        return this.fingerprints;
    }

    public FingerprintRoot getRoot() {
        return this.root;
    }

    public AnchorTransaction getTransaction() {
        return this.transaction;
    }

    public Instant getSentAt() {
        return this.sentAt;
    }

    public AnchoringProgress getProgress() {
        return this.progress;
    }
}
