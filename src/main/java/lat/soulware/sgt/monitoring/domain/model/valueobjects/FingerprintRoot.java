package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import java.util.regex.Pattern;

import lat.soulware.sgt.monitoring.domain.model.exceptions.InvalidFingerprintRootException;
import lat.soulware.sgt.shared.domain.model.valueobjects.ValueObject;

/**
 * The root of the Merkle tree over a batch of scan fingerprints, which is what a blockchain
 * transaction records for the whole batch. Changing any fingerprint in the batch changes it.
 *
 * @param value the SHA-256 digest in lowercase hexadecimal, 64 characters
 */
public record FingerprintRoot(String value) implements ValueObject {

    private static final Pattern SHA_256 = Pattern.compile("^[0-9a-f]{64}$");

    public FingerprintRoot {
        if (value == null || !SHA_256.matcher(value).matches()) {
            throw new InvalidFingerprintRootException(value);
        }
    }
}
