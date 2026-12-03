package lat.soulware.sgt.monitoring.infrastructure.persistence.anchorbatches;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;

import lat.soulware.sgt.monitoring.domain.model.aggregates.AnchorBatch;
import lat.soulware.sgt.monitoring.domain.model.exceptions.AnchorBatchNotFoundException;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorBatchId;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorTransaction;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoredFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoringProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.TransactionHash;
import lat.soulware.sgt.monitoring.domain.repositories.AnchorBatchRepository;
import lat.soulware.sgt.monitoring.infrastructure.persistence.anchorbatches.jpa.AnchorBatchEntity;
import lat.soulware.sgt.monitoring.infrastructure.persistence.anchorbatches.jpa.AnchorBatchJpaRepository;
import lat.soulware.sgt.monitoring.infrastructure.persistence.anchorbatches.jpa.AnchoredFingerprintRow;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.shared.domain.model.exceptions.EntityNotFoundException;
import lat.soulware.sgt.shared.infrastructure.persistence.adapter.JpaRepositoryToDomainRepositoryAdapter;

/** Stores anchor batches in {@code anchor_batches}, their fingerprints in {@code anchor_batch_fingerprints}. */
@Repository
public class JpaAnchorBatchRepositoryAdapter
    extends JpaRepositoryToDomainRepositoryAdapter<AnchorBatch, AnchorBatchId, AnchorBatchEntity, UUID>
    implements AnchorBatchRepository {

    /** How {@code status} names each stage of a batch. */
    private static final String SENT = "SENT";
    private static final String CONFIRMED = "CONFIRMED";
    private static final String FAILED = "FAILED";

    private final AnchorBatchJpaRepository delegate;
    private final ApplicationEventPublisher publisher;

    public JpaAnchorBatchRepositoryAdapter(AnchorBatchJpaRepository delegate, ApplicationEventPublisher publisher) {
        this.delegate = delegate;
        this.publisher = publisher;
    }

    @Override
    protected AnchorBatchJpaRepository delegate() {
        return this.delegate;
    }

    @Override
    protected ApplicationEventPublisher publisher() {
        return this.publisher;
    }

    @Override
    protected AnchorBatchEntity toEntity(AnchorBatch aggregate) {
        List<AnchoredFingerprintRow> fingerprints = aggregate.getFingerprints().stream()
            .map(anchored -> new AnchoredFingerprintRow(
                anchored.fieldSheetId().value(),
                anchored.fingerprint().value()
            ))
            .toList();
        String status = switch (aggregate.getProgress()) {
            case AnchoringProgress.Sent sent -> SENT;
            case AnchoringProgress.Confirmed confirmed -> CONFIRMED;
            case AnchoringProgress.Failed failed -> FAILED;
        };
        Long blockNumber = aggregate.getProgress() instanceof AnchoringProgress.Confirmed confirmed
            ? confirmed.blockNumber()
            : null;
        Instant minedAt = aggregate.getProgress() instanceof AnchoringProgress.Confirmed confirmed
            ? confirmed.minedAt()
            : null;

        return new AnchorBatchEntity(
            aggregate.getId().value(),
            aggregate.getRoot().value(),
            aggregate.getTransaction().hash().value(),
            aggregate.getTransaction().chainId(),
            aggregate.getSentAt(),
            status,
            blockNumber,
            minedAt,
            fingerprints
        );
    }

    @Override
    protected AnchorBatch toAggregate(AnchorBatchEntity entity) {
        List<AnchoredFingerprint> fingerprints = entity.getFingerprints().stream()
            .map(row -> new AnchoredFingerprint(
                new FieldSheetId(row.getFieldSheetId()),
                new ScanFingerprint(row.getFingerprint())
            ))
            .toList();
        AnchoringProgress progress = switch (entity.getStatus()) {
            case SENT -> new AnchoringProgress.Sent();
            case CONFIRMED -> new AnchoringProgress.Confirmed(entity.getBlockNumber(), entity.getMinedAt());
            case FAILED -> new AnchoringProgress.Failed();
            default -> throw new IllegalStateException("Unknown anchor batch status %s".formatted(entity.getStatus()));
        };

        return AnchorBatch.reconstitute(
            new AnchorBatchId(entity.getId()),
            fingerprints,
            new FingerprintRoot(entity.getRoot()),
            new AnchorTransaction(new TransactionHash(entity.getTransactionHash()), entity.getChainId()),
            entity.getSentAt(),
            progress
        );
    }

    @Override
    public List<AnchorBatch> findSent() {
        return this.delegate.findByStatus(SENT).stream()
            .map(this::toAggregate)
            .toList();
    }

    @Override
    protected UUID keyOf(AnchorBatchEntity entity) {
        return entity.getId();
    }

    @Override
    protected EntityNotFoundException notFound(Collection<AnchorBatchId> missing) {
        return new AnchorBatchNotFoundException(missing);
    }
}
