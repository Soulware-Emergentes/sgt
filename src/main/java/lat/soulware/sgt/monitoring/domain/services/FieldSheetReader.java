package lat.soulware.sgt.monitoring.domain.services;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReadingOutcome;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.shared.domain.services.DomainService;

/**
 * Reads what a field sheet's scanned PDF says, so its reviewer starts from a suggestion instead of a
 * blank form. A scan it cannot make sense of is read as nothing. A reader or a store that cannot be
 * reached is a failed attempt, which the field sheet's reading counts.
 */
public interface FieldSheetReader extends DomainService {

    /**
     * @param key where the scanned PDF sits in the object store
     * @return what the scan was read to say, with whatever could not be made out left out, or a
     *         failure when the scan or the reader could not be reached
     */
    ReadingOutcome read(ScanKey key);
}
