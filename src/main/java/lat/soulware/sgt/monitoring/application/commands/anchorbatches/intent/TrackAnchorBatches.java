package lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent;

import lat.soulware.sgt.shared.application.commands.intent.CommandIntent;

/** Record where each batch whose transaction is not mined yet stands on the chain. */
public record TrackAnchorBatches() implements CommandIntent {
}
