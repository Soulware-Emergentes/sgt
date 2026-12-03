package lat.soulware.sgt.monitoring.interfaces.schedules.anchorbatches;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lat.soulware.sgt.monitoring.application.commands.anchorbatches.AnchorBatchCommandService;
import lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent.AnchorFingerprints;
import lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent.TrackAnchorBatches;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.AnchorBatchQueryService;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.criteria.UnanchoredFingerprints;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoredFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;

/**
 * Anchors the fingerprints of newly submitted field sheets as one batch at a time, and tracks the
 * batches sent until the chain mines or drops them. The first run comes one interval after startup,
 * and each next one an interval after the previous one ended, so runs never overlap; with a single
 * instance, two batches never anchor the same field sheet.
 */
@Component
public class AnchorBatchSchedule {

    /** The most fingerprints one batch anchors; any more wait for the next run. */
    private static final int MAX_BATCH_SIZE = 256;

    private final AnchorBatchCommandService anchorBatchCommandService;
    private final AnchorBatchQueryService anchorBatchQueryService;

    public AnchorBatchSchedule(
        AnchorBatchCommandService anchorBatchCommandService,
        AnchorBatchQueryService anchorBatchQueryService
    ) {
        this.anchorBatchCommandService = anchorBatchCommandService;
        this.anchorBatchQueryService = anchorBatchQueryService;
    }

    /** Sends nothing when every fingerprint is anchored already. */
    @Scheduled(
        initialDelayString = "${monitoring.anchoring.interval}",
        fixedDelayString = "${monitoring.anchoring.interval}"
    )
    public void anchor() {
        List<AnchoredFingerprint> unanchored = this.anchorBatchQueryService
            .unanchored(new UnanchoredFingerprints(MAX_BATCH_SIZE))
            .fingerprints()
            .stream()
            .map(result -> new AnchoredFingerprint(
                new FieldSheetId(result.fieldSheetId()),
                new ScanFingerprint(result.fingerprint())
            ))
            .toList();
        if (!unanchored.isEmpty()) {
            this.anchorBatchCommandService.anchor(new AnchorFingerprints(unanchored));
        }
    }

    @Scheduled(
        initialDelayString = "${monitoring.anchoring.tracking-interval}",
        fixedDelayString = "${monitoring.anchoring.tracking-interval}"
    )
    public void track() {
        this.anchorBatchCommandService.track(new TrackAnchorBatches());
    }
}
