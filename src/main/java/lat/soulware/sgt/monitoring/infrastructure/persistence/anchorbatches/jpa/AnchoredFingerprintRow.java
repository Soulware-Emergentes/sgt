package lat.soulware.sgt.monitoring.infrastructure.persistence.anchorbatches.jpa;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One fingerprint a batch anchors, as a row of {@code anchor_batch_fingerprints}. */
@Embeddable
public class AnchoredFingerprintRow {

    @Column(name = "field_sheet_id", nullable = false)
    private UUID fieldSheetId;

    @Column(nullable = false)
    private String fingerprint;

    /** For JPA. */
    protected AnchoredFingerprintRow() {
    }

    public AnchoredFingerprintRow(UUID fieldSheetId, String fingerprint) {
        this.fieldSheetId = fieldSheetId;
        this.fingerprint = fingerprint;
    }

    public UUID getFieldSheetId() {
        return this.fieldSheetId;
    }

    public String getFingerprint() {
        return this.fingerprint;
    }
}
