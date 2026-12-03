package lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses;

import java.time.Instant;

/**
 * The anchoring of a field sheet's scan fingerprint on the blockchain.
 *
 * @param status          SENT while its transaction waits to be mined, CONFIRMED once mined
 * @param transactionHash the transaction recording the root of the batch it belongs to, to look up on
 *                        a block explorer for the chain
 * @param chainId         the chain it was sent to, such as 11155111 for Sepolia or 31337 for a local
 *                        Anvil
 * @param blockNumber     the block it was mined into, null until CONFIRMED
 * @param minedAt         when that block was mined, null until CONFIRMED
 */
public record AnchoringResponse(
    String status,
    String transactionHash,
    long chainId,
    Long blockNumber,
    Instant minedAt
) {
}
