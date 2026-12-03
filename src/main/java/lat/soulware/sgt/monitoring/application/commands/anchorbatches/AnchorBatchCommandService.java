package lat.soulware.sgt.monitoring.application.commands.anchorbatches;

import org.springframework.stereotype.Service;

import lat.soulware.sgt.monitoring.application.commands.anchorbatches.handlers.AnchorFingerprintsHandler;
import lat.soulware.sgt.monitoring.application.commands.anchorbatches.handlers.TrackAnchorBatchesHandler;
import lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent.AnchorFingerprints;
import lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent.TrackAnchorBatches;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorBatchId;
import lat.soulware.sgt.shared.application.commands.CommandService;

/** The write entry point for anchor batches. */
@Service
public class AnchorBatchCommandService implements CommandService {

    private final AnchorFingerprintsHandler anchorFingerprintsHandler;
    private final TrackAnchorBatchesHandler trackAnchorBatchesHandler;

    public AnchorBatchCommandService(
        AnchorFingerprintsHandler anchorFingerprintsHandler,
        TrackAnchorBatchesHandler trackAnchorBatchesHandler
    ) {
        this.anchorFingerprintsHandler = anchorFingerprintsHandler;
        this.trackAnchorBatchesHandler = trackAnchorBatchesHandler;
    }

    public AnchorBatchId anchor(AnchorFingerprints command) {
        return this.anchorFingerprintsHandler.handle(command);
    }

    public void track(TrackAnchorBatches command) {
        this.trackAnchorBatchesHandler.handle(command);
    }
}
