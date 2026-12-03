package lat.soulware.sgt.monitoring.application.commands.anchorbatches.handlers;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent.AnchorFingerprints;
import lat.soulware.sgt.monitoring.domain.model.aggregates.AnchorBatch;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorBatchId;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorTransaction;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoredFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.monitoring.domain.repositories.AnchorBatchRepository;
import lat.soulware.sgt.monitoring.domain.services.Blockchain;
import lat.soulware.sgt.monitoring.domain.services.FingerprintTree;
import lat.soulware.sgt.shared.application.commands.handlers.CommandHandler;

/**
 * Anchors fingerprints as one batch: the root of the tree over them is sent to the chain in one
 * transaction, and the batch is stored as sent.
 *
 * <p>The transaction is sent before the batch is stored. A batch whose storing fails leaves its root
 * on the chain unrecorded, and its fingerprints go out again in the next batch: a transaction spent
 * twice, and nothing lost.
 */
@Service
@Transactional
public class AnchorFingerprintsHandler implements CommandHandler {

    private final AnchorBatchRepository anchorBatchRepository;
    private final FingerprintTree fingerprintTree;
    private final Blockchain blockchain;

    public AnchorFingerprintsHandler(
        AnchorBatchRepository anchorBatchRepository,
        FingerprintTree fingerprintTree,
        Blockchain blockchain
    ) {
        this.anchorBatchRepository = anchorBatchRepository;
        this.fingerprintTree = fingerprintTree;
        this.blockchain = blockchain;
    }

    public AnchorBatchId handle(AnchorFingerprints command) {
        FingerprintRoot root = this.fingerprintTree.rootOf(
            command.fingerprints().stream().map(AnchoredFingerprint::fingerprint).toList()
        );
        AnchorTransaction transaction = this.blockchain.anchor(root);

        return this.anchorBatchRepository.save(AnchorBatch.send(
            new AnchorBatchId(UUID.randomUUID()),
            command.fingerprints(),
            root,
            transaction,
            Instant.now()
        )).getId();
    }
}
