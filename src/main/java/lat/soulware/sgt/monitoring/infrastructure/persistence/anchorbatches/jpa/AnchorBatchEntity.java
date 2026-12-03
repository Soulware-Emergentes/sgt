package lat.soulware.sgt.monitoring.infrastructure.persistence.anchorbatches.jpa;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/** The row storing an anchor batch, with its fingerprints in the order its root was computed over. */
@Entity
@Table(name = "anchor_batches")
public class AnchorBatchEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String root;

    @Column(name = "transaction_hash", nullable = false, unique = true)
    private String transactionHash;

    @Column(name = "chain_id", nullable = false)
    private long chainId;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    @Column(nullable = false)
    private String status;

    @Column(name = "block_number")
    private Long blockNumber;

    @Column(name = "mined_at")
    private Instant minedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "anchor_batch_fingerprints", joinColumns = @JoinColumn(name = "anchor_batch_id"))
    @OrderColumn(name = "position")
    private List<AnchoredFingerprintRow> fingerprints = new ArrayList<>();

    /** For JPA. */
    protected AnchorBatchEntity() {
    }

    public AnchorBatchEntity(
        UUID id,
        String root,
        String transactionHash,
        long chainId,
        Instant sentAt,
        String status,
        Long blockNumber,
        Instant minedAt,
        List<AnchoredFingerprintRow> fingerprints
    ) {
        this.id = id;
        this.root = root;
        this.transactionHash = transactionHash;
        this.chainId = chainId;
        this.sentAt = sentAt;
        this.status = status;
        this.blockNumber = blockNumber;
        this.minedAt = minedAt;
        this.fingerprints = new ArrayList<>(fingerprints);
    }

    public UUID getId() {
        return this.id;
    }

    public String getRoot() {
        return this.root;
    }

    public String getTransactionHash() {
        return this.transactionHash;
    }

    public long getChainId() {
        return this.chainId;
    }

    public Instant getSentAt() {
        return this.sentAt;
    }

    public String getStatus() {
        return this.status;
    }

    public Long getBlockNumber() {
        return this.blockNumber;
    }

    public Instant getMinedAt() {
        return this.minedAt;
    }

    public List<AnchoredFingerprintRow> getFingerprints() {
        return this.fingerprints;
    }
}
