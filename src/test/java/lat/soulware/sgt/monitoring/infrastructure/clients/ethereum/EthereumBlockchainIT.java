package lat.soulware.sgt.monitoring.infrastructure.clients.ethereum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.http.HttpService;

import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorTransaction;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoringProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.TransactionHash;

/**
 * Anchors against a real Anvil node, which mines each transaction as it arrives. The keys are the
 * first two of the accounts Anvil funds, as its documentation publishes them.
 */
@Testcontainers
class EthereumBlockchainIT {

    private static final int RPC_PORT = 8545;
    private static final long ANVIL_CHAIN_ID = 31337;
    private static final String SGT_KEY = "0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80";
    private static final String STRANGER_KEY = "0x59c6995e998f97a5a0044966f0945389dc9e86dae88c7a8412f4603b6b78690d";
    private static final FingerprintRoot ROOT = new FingerprintRoot("ab".repeat(32));

    @Container
    private static final GenericContainer<?> ANVIL = new GenericContainer<>("ghcr.io/foundry-rs/foundry:v1.4.4")
        // The image runs its command through a shell, so it is one argument.
        .withCommand(new String[] {"anvil --host 0.0.0.0"})
        .withExposedPorts(RPC_PORT)
        .waitingFor(Wait.forLogMessage(".*Listening on.*", 1));

    private static Web3j node;

    @BeforeAll
    static void connect() {
        node = Web3j.build(new HttpService("http://%s:%d".formatted(ANVIL.getHost(), ANVIL.getMappedPort(RPC_PORT))));
    }

    @AfterAll
    static void disconnect() {
        node.shutdown();
    }

    @Test
    void anAnchoredRootIsReadBackOnceMined() throws InterruptedException {
        EthereumBlockchain blockchain = new EthereumBlockchain(node, Credentials.create(SGT_KEY));

        AnchorTransaction transaction = blockchain.anchor(ROOT);

        assertEquals(ANVIL_CHAIN_ID, transaction.chainId());
        Optional<AnchoringProgress> progress = awaitMined(blockchain, transaction);
        assertTrue(progress.isPresent());
        assertInstanceOf(AnchoringProgress.Confirmed.class, progress.get());
        assertEquals(Optional.of(ROOT), blockchain.rootRecordedBy(transaction));
    }

    /** Anvil mines each transaction as it arrives, but its receipt can take a moment to be served. */
    private static Optional<AnchoringProgress> awaitMined(EthereumBlockchain blockchain, AnchorTransaction transaction)
        throws InterruptedException {
        Instant deadline = Instant.now().plusSeconds(10);
        Optional<AnchoringProgress> progress = blockchain.progressOf(transaction);
        while (progress.orElse(null) instanceof AnchoringProgress.Sent && Instant.now().isBefore(deadline)) {
            Thread.sleep(50);
            progress = blockchain.progressOf(transaction);
        }
        return progress;
    }

    @Test
    void aTransactionTheChainNeverSawIsUnknownToIt() {
        EthereumBlockchain blockchain = new EthereumBlockchain(node, Credentials.create(SGT_KEY));
        AnchorTransaction unseen = new AnchorTransaction(new TransactionHash("0x" + "0".repeat(64)), ANVIL_CHAIN_ID);

        assertEquals(Optional.empty(), blockchain.progressOf(unseen));
        assertEquals(Optional.empty(), blockchain.rootRecordedBy(unseen));
    }

    @Test
    void aRootRecordedByAnotherAccountVouchesForNothing() {
        AnchorTransaction stranger = new EthereumBlockchain(node, Credentials.create(STRANGER_KEY)).anchor(ROOT);
        EthereumBlockchain sgt = new EthereumBlockchain(node, Credentials.create(SGT_KEY));

        assertEquals(Optional.empty(), sgt.rootRecordedBy(stranger));
    }
}
