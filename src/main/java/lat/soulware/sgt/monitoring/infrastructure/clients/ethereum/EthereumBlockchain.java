package lat.soulware.sgt.monitoring.infrastructure.clients.ethereum;

import java.io.IOException;
import java.math.BigInteger;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.Response;
import org.web3j.protocol.core.methods.response.EthBlock;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.core.methods.response.Transaction;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.tx.RawTransactionManager;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorTransaction;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoringProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.TransactionHash;
import lat.soulware.sgt.monitoring.domain.services.Blockchain;
import lat.soulware.sgt.shared.infrastructure.exceptions.InfrastructureException;

/**
 * Anchors roots on an Ethereum chain the simplest way it allows: a transaction from sgt's account to
 * itself, moving no ether, whose data is the root's 32 bytes. No contract is deployed; the chain
 * records the data with the transaction, and anyone reads it back by the transaction's hash.
 *
 * <p>The fee follows EIP-1559: the tip the node suggests, over twice the latest base fee, so the
 * transaction stays includable while the base fee rises for a few blocks. What is not spent is never
 * charged.
 */
@Component
public class EthereumBlockchain implements Blockchain {

    /**
     * A plain transfer costs 21,000 gas, and 32 bytes of data at most 512 more, or 1,280 under the
     * calldata floor of EIP-7623. Unused gas is not charged.
     */
    private static final BigInteger GAS_LIMIT = BigInteger.valueOf(30_000);
    private static final BigInteger BASE_FEE_HEADROOM = BigInteger.TWO;
    private static final Pattern ROOT_DATA = Pattern.compile("^0x([0-9a-f]{64})$");

    private final Web3j node;
    private final Credentials account;

    public EthereumBlockchain(Web3j node, Credentials account) {
        this.node = node;
        this.account = account;
    }

    @Override
    public AnchorTransaction anchor(FingerprintRoot root) {
        try {
            long chainId = answer(this.node.ethChainId().send()).getChainId().longValueExact();
            BigInteger baseFee = answer(this.node.ethGetBlockByNumber(DefaultBlockParameterName.LATEST, false).send())
                .getBlock()
                .getBaseFeePerGas();
            BigInteger tip = answer(this.node.ethMaxPriorityFeePerGas().send()).getMaxPriorityFeePerGas();
            BigInteger maxFee = baseFee.multiply(BASE_FEE_HEADROOM).add(tip);

            EthSendTransaction sent = answer(new RawTransactionManager(this.node, this.account, chainId)
                .sendEIP1559Transaction(
                    chainId,
                    tip,
                    maxFee,
                    GAS_LIMIT,
                    this.account.getAddress(),
                    "0x" + root.value(),
                    BigInteger.ZERO,
                    false
                ));

            return new AnchorTransaction(new TransactionHash(sent.getTransactionHash()), chainId);
        } catch (IOException e) {
            throw new InfrastructureException("Anchoring root %s failed".formatted(root.value()), e);
        }
    }

    @Override
    public Optional<AnchoringProgress> progressOf(AnchorTransaction transaction) {
        String hash = transaction.hash().value();
        try {
            Optional<TransactionReceipt> receipt = answer(this.node.ethGetTransactionReceipt(hash).send())
                .getTransactionReceipt();
            if (receipt.isEmpty()) {
                boolean isPending = answer(this.node.ethGetTransactionByHash(hash).send())
                    .getTransaction()
                    .isPresent();
                return isPending
                    ? Optional.of(new AnchoringProgress.Sent())
                    : Optional.empty();
            }
            if (!receipt.get().isStatusOK()) {
                return Optional.of(new AnchoringProgress.Failed());
            }
            EthBlock.Block block = answer(this.node.ethGetBlockByHash(receipt.get().getBlockHash(), false).send())
                .getBlock();

            return Optional.of(new AnchoringProgress.Confirmed(
                receipt.get().getBlockNumber().longValueExact(),
                Instant.ofEpochSecond(block.getTimestamp().longValueExact())
            ));
        } catch (IOException e) {
            throw new InfrastructureException("Tracking transaction %s failed".formatted(hash), e);
        }
    }

    @Override
    public Optional<FingerprintRoot> rootRecordedBy(AnchorTransaction transaction) {
        String hash = transaction.hash().value();
        try {
            boolean isMined = answer(this.node.ethGetTransactionReceipt(hash).send())
                .getTransactionReceipt()
                .filter(TransactionReceipt::isStatusOK)
                .isPresent();
            if (!isMined) {
                return Optional.empty();
            }

            return answer(this.node.ethGetTransactionByHash(hash).send())
                .getTransaction()
                .filter(this::isSentBySgt)
                .map(Transaction::getInput)
                .map(ROOT_DATA::matcher)
                .filter(Matcher::matches)
                .map(data -> new FingerprintRoot(data.group(1)));
        } catch (IOException e) {
            throw new InfrastructureException("Reading transaction %s failed".formatted(hash), e);
        }
    }

    /** A root recorded by anyone else's account would vouch for nothing sgt anchored. */
    private boolean isSentBySgt(Transaction transaction) {
        return this.account.getAddress().equalsIgnoreCase(transaction.getFrom());
    }

    /** A node answers a failed call with an error in the body rather than an HTTP failure. */
    private static <T extends Response<?>> T answer(T response) {
        if (response.hasError()) {
            throw new InfrastructureException(
                "The Ethereum node refused the call: %s".formatted(response.getError().getMessage()),
                null
            );
        }
        return response;
    }
}
