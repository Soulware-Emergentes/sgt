package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import java.util.regex.Pattern;

import lat.soulware.sgt.monitoring.domain.model.exceptions.InvalidScanFingerprintException;
import lat.soulware.sgt.shared.domain.model.valueobjects.ValueObject;

/**
 * The SHA-256 digest of a field sheet's scanned PDF, taken when it is submitted. A scan whose digest
 * no longer matches it was altered after the submission.
 *
 * @param value the digest in lowercase hexadecimal, 64 characters
 */
public record ScanFingerprint(String value) implements ValueObject {

    private static final Pattern SHA_256 = Pattern.compile("^[0-9a-f]{64}$");

    public ScanFingerprint {
        if (value == null || !SHA_256.matcher(value).matches()) {
            throw new InvalidScanFingerprintException(value);
        }
    }
}
