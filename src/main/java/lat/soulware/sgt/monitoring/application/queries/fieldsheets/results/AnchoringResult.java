package lat.soulware.sgt.monitoring.application.queries.fieldsheets.results;

import java.time.Instant;

import lat.soulware.sgt.shared.application.queries.results.QueryResult;

/**
 * The anchoring of a field sheet's scan fingerprint on the blockchain, by the batch that anchored it.
 *
 * @param status          SENT while its transaction waits to be mined, CONFIRMED once mined
 * @param transactionHash the transaction recording the batch's root, to look up on the chain
 * @param chainId         the chain it was sent to, such as 11155111 for Sepolia
 * @param blockNumber     the block it was mined into, null until CONFIRMED
 * @param minedAt         when that block was mined, null until CONFIRMED
 */
public record AnchoringResult(
    String status,
    String transactionHash,
    long chainId,
    Long blockNumber,
    Instant minedAt
) implements QueryResult {
}
