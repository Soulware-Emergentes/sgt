package lat.soulware.sgt.monitoring.infrastructure.clients.ethereum;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.http.HttpService;

/**
 * The Ethereum chain fingerprints are anchored on, reached through a node's JSON-RPC endpoint, and
 * sgt's account on it. Every Ethereum chain answers the same API, so a local Anvil, the Sepolia test
 * network and mainnet differ only in these two values.
 */
@Configuration
public class EthereumConfiguration {

    @Bean
    public Web3j ethereumNode(@Value("${monitoring.blockchain.rpc-url}") String rpcUrl) {
        return Web3j.build(new HttpService(rpcUrl));
    }

    @Bean
    public Credentials ethereumAccount(@Value("${monitoring.blockchain.private-key}") String privateKey) {
        return Credentials.create(privateKey);
    }
}
