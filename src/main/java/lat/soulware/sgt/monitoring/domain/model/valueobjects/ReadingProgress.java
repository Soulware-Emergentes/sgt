package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import lat.soulware.sgt.monitoring.domain.model.exceptions.InvalidReadingAttemptsException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingReadingException;
import lat.soulware.sgt.shared.domain.model.valueobjects.HoldsNoInvariants;
import lat.soulware.sgt.shared.domain.model.valueobjects.ValueObject;

/**
 * Where the automatic reading of a field sheet's scan stands, each stage carrying only what it has.
 *
 * <p>A field sheet's reading starts as it is submitted, its scan already uploaded, and is retried on its
 * own a few times before it is given up as failed. A failed reading is started again only by hand.
 * Only a done reading holds what was read.
 */
public sealed interface ReadingProgress extends ValueObject
    permits ReadingProgress.NotRequested, ReadingProgress.Started, ReadingProgress.Done, ReadingProgress.Failed {

    /**
     * Never read: the field sheet was submitted before scans were read on submission. Only such a
     * field sheet is in this stage, and only until someone requests its reading.
     */
    @HoldsNoInvariants
    record NotRequested() implements ReadingProgress {
    }

    /**
     * Being read.
     *
     * @param attempts the tries so far, this one included, at least one
     */
    record Started(int attempts) implements ReadingProgress {

        public Started {
            if (attempts < 1) {
                throw new InvalidReadingAttemptsException(attempts);
            }
        }

        /** @return the reading on its next attempt */
        public Started next() {
            return new Started(this.attempts + 1);
        }
    }

    /**
     * Read.
     *
     * @param reading what the scan was read to say, which may be nothing
     */
    record Done(FieldSheetReading reading) implements ReadingProgress {

        public Done {
            if (reading == null) {
                throw new MissingReadingException();
            }
        }
    }

    /** Every attempt failed to reach the reader; it waits for someone to start it again. */
    @HoldsNoInvariants
    record Failed() implements ReadingProgress {
    }
}
