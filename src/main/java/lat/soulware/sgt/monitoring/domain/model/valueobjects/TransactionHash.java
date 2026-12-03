package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import java.util.regex.Pattern;

import lat.soulware.sgt.monitoring.domain.model.exceptions.InvalidTransactionHashException;
import lat.soulware.sgt.shared.domain.model.valueobjects.ValueObject;

/**
 * The hash a blockchain knows a transaction by.
 *
 * @param value {@code 0x} followed by 64 lowercase hexadecimal characters
 */
public record TransactionHash(String value) implements ValueObject {

    private static final Pattern HASH = Pattern.compile("^0x[0-9a-f]{64}$");

    public TransactionHash {
        if (value == null || !HASH.matcher(value).matches()) {
            throw new InvalidTransactionHashException(value);
        }
    }
}
