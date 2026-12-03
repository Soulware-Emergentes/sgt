package lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent;

import java.util.List;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoredFingerprint;
import lat.soulware.sgt.shared.application.commands.intent.CommandIntent;

/**
 * Anchor field sheets' scan fingerprints no batch anchored yet, as one batch.
 *
 * @param fingerprints the fingerprints, in the order the batch's root is computed over, at least one
 */
public record AnchorFingerprints(List<AnchoredFingerprint> fingerprints) implements CommandIntent {

    public AnchorFingerprints {
        fingerprints = List.copyOf(fingerprints);
    }
}
