package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import lat.soulware.sgt.monitoring.domain.model.exceptions.InvalidChainIdException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingAnchorTransactionException;
import lat.soulware.sgt.shared.domain.model.valueobjects.ValueObject;

/**
 * The blockchain transaction recording a batch's fingerprint root.
 *
 * @param hash    the transaction's hash
 * @param chainId the chain it was sent to, such as 11155111 for Sepolia or 31337 for a local Anvil
 */
public record AnchorTransaction(TransactionHash hash, long chainId) implements ValueObject {

    public AnchorTransaction {
        if (hash == null) {
            throw new MissingAnchorTransactionException();
        }
        if (chainId <= 0) {
            throw new InvalidChainIdException(chainId);
        }
    }
}
