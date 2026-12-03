package lat.soulware.sgt.monitoring.application.commands.anchorbatches.handlers;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent.TrackAnchorBatches;
import lat.soulware.sgt.monitoring.domain.model.aggregates.AnchorBatch;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoringProgress;
import lat.soulware.sgt.monitoring.domain.repositories.AnchorBatchRepository;
import lat.soulware.sgt.monitoring.domain.services.Blockchain;
import lat.soulware.sgt.shared.application.commands.handlers.CommandHandler;

/**
 * Asks the chain where each sent batch's transaction stands and records it, confirming the batches
 * whose transaction was mined and failing those whose transaction was reverted or dropped. A failed
 * batch's fingerprints are anchored again by the next batch.
 */
@Service
@Transactional
public class TrackAnchorBatchesHandler implements CommandHandler {

    private final AnchorBatchRepository anchorBatchRepository;
    private final Blockchain blockchain;

    public TrackAnchorBatchesHandler(AnchorBatchRepository anchorBatchRepository, Blockchain blockchain) {
        this.anchorBatchRepository = anchorBatchRepository;
        this.blockchain = blockchain;
    }

    public void handle(TrackAnchorBatches command) {
        for (AnchorBatch batch : this.anchorBatchRepository.findSent()) {
            Optional<AnchoringProgress> progress = this.blockchain.progressOf(batch.getTransaction());
            if (progress.isPresent()) {
                batch.recordProgress(progress.get());
            } else {
                batch.recordUnknownToChain(Instant.now());
            }
            this.anchorBatchRepository.save(batch);
        }
    }
}
