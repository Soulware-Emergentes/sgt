package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import java.util.Optional;

import lat.soulware.sgt.shared.domain.model.valueobjects.HoldsNoInvariants;
import lat.soulware.sgt.shared.domain.model.valueobjects.ValueObject;

/**
 * How one attempt at reading a scan went: it read something, possibly nothing, or the reader failed.
 *
 * @param reading what was read, null when the reader failed
 */
@HoldsNoInvariants
public record ReadingOutcome(FieldSheetReading reading) implements ValueObject {

    /** @return an attempt the reader failed */
    public static ReadingOutcome failure() {
        return new ReadingOutcome(null);
    }

    /** @return what was read, empty when the reader failed */
    public Optional<FieldSheetReading> read() {
        return Optional.ofNullable(this.reading);
    }
}
