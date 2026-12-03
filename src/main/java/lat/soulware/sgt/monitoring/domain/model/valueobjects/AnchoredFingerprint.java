package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingAnchoredFieldSheetException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingScanFingerprintException;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.shared.domain.model.valueobjects.ValueObject;

/**
 * A field sheet's scan fingerprint, as a batch anchors it.
 *
 * @param fieldSheetId the field sheet whose scan it is
 * @param fingerprint  the fingerprint taken when the field sheet was submitted
 */
public record AnchoredFingerprint(FieldSheetId fieldSheetId, ScanFingerprint fingerprint) implements ValueObject {

    public AnchoredFingerprint {
        if (fieldSheetId == null) {
            throw new MissingAnchoredFieldSheetException();
        }
        if (fingerprint == null) {
            throw new MissingScanFingerprintException();
        }
    }
}
