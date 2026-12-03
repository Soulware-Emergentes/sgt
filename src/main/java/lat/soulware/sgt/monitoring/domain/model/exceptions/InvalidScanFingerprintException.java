package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when a {@link lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint} is not a SHA-256 digest written in hexadecimal. */
public final class InvalidScanFingerprintException extends BusinessRuleViolationException {

    public InvalidScanFingerprintException(String rejected) {
        super(rejected);
    }
}
