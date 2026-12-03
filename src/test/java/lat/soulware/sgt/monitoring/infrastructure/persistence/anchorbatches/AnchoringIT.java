package lat.soulware.sgt.monitoring.infrastructure.persistence.anchorbatches;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import lat.soulware.sgt.monitoring.application.commands.anchorbatches.AnchorBatchCommandService;
import lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent.AnchorFingerprints;
import lat.soulware.sgt.monitoring.application.commands.anchorbatches.intent.TrackAnchorBatches;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.AnchorBatchQueryService;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.criteria.UnanchoredFingerprints;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.results.UnanchoredFingerprintResult;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.FieldSheetQueryService;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.criteria.FieldSheetById;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.criteria.ScanIntegrityOfFieldSheet;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.results.FieldSheetResult;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.results.ScanIntegrityResult;
import lat.soulware.sgt.monitoring.domain.model.aggregates.FieldSheet;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorTransaction;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoredFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoringProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetCode;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetScan;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetStatus;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReadingProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SubmissionDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SubmissionYear;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.TaskCode;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.TransactionHash;
import lat.soulware.sgt.monitoring.domain.repositories.FieldSheetRepository;
import lat.soulware.sgt.monitoring.domain.services.Blockchain;
import lat.soulware.sgt.monitoring.domain.services.FingerprintTree;
import lat.soulware.sgt.monitoring.domain.services.ScanStore;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.people.publishedlanguage.FieldAgentId;
import lat.soulware.sgt.support.PostgresIntegrationTest;

/**
 * Anchors field sheets' fingerprints through the services, against a stub of the chain, and checks
 * what the reads say about them afterwards.
 *
 * <p>The field sheets are submitted in 2001, before any other integration test's, so they come first
 * among the unanchored, and the test's transaction keeps them from every other test.
 */
@SpringBootTest
@Transactional
class AnchoringIT extends PostgresIntegrationTest {

    private static final ScanFingerprint FIRST = new ScanFingerprint("01".repeat(32));
    private static final ScanFingerprint SECOND = new ScanFingerprint("02".repeat(32));
    private static final AnchorTransaction TRANSACTION = new AnchorTransaction(new TransactionHash("0x" + "ab".repeat(32)), 31337);
    private static final AnchoringProgress.Confirmed MINED = new AnchoringProgress.Confirmed(7, Instant.parse("2026-12-01T10:00:00Z"));

    @MockitoBean
    private Blockchain blockchain;

    @MockitoBean
    private ScanStore scanStore;

    @Autowired
    private AnchorBatchCommandService anchorBatchCommandService;

    @Autowired
    private AnchorBatchQueryService anchorBatchQueryService;

    @Autowired
    private FieldSheetQueryService fieldSheetQueryService;

    @Autowired
    private FieldSheetRepository fieldSheetRepository;

    @Autowired
    private FingerprintTree fingerprintTree;

    @Autowired
    private EntityManager entityManager;

    private FieldSheetId first;
    private FieldSheetId second;

    @BeforeEach
    void storeTwoFingerprintedFieldSheets() {
        this.first = this.store(1, FIRST, LocalDateTime.of(2001, 1, 1, 9, 0));
        this.second = this.store(2, SECOND, LocalDateTime.of(2001, 1, 2, 9, 0));
        when(this.blockchain.anchor(any())).thenReturn(TRANSACTION);
    }

    @Test
    void aFieldSheetIsUnanchoredUntilABatchAnchorsIt() {
        assertThat(this.unanchoredFirstTwo()).containsExactly(
            new AnchoredFingerprint(this.first, FIRST),
            new AnchoredFingerprint(this.second, SECOND)
        );

        this.anchor(List.of(new AnchoredFingerprint(this.first, FIRST)));

        assertThat(this.unanchoredFirstTwo()).doesNotContain(new AnchoredFingerprint(this.first, FIRST));
    }

    @Test
    void theBatchRecordsTheRootOfItsFingerprints() {
        this.anchor(List.of(new AnchoredFingerprint(this.first, FIRST), new AnchoredFingerprint(this.second, SECOND)));

        verify(this.blockchain).anchor(this.fingerprintTree.rootOf(List.of(FIRST, SECOND)));
    }

    @Test
    void aFieldSheetOnlyAFailedBatchAnchoredIsAnchoredAgain() {
        this.anchor(List.of(new AnchoredFingerprint(this.first, FIRST)));
        when(this.blockchain.progressOf(TRANSACTION)).thenReturn(Optional.of(new AnchoringProgress.Failed()));

        this.track();

        assertThat(this.unanchoredFirstTwo()).contains(new AnchoredFingerprint(this.first, FIRST));
    }

    @Test
    void aMinedBatchShowsAsConfirmedOnItsFieldSheets() {
        this.anchor(List.of(new AnchoredFingerprint(this.first, FIRST)));
        when(this.blockchain.progressOf(TRANSACTION)).thenReturn(Optional.of(MINED));

        this.track();

        FieldSheetResult fieldSheet = this.fieldSheetQueryService.byId(new FieldSheetById(this.first.value(), null));
        assertThat(fieldSheet.scanFingerprint()).isEqualTo(FIRST.value());
        assertThat(fieldSheet.anchoring().status()).isEqualTo("CONFIRMED");
        assertThat(fieldSheet.anchoring().transactionHash()).isEqualTo(TRANSACTION.hash().value());
        assertThat(fieldSheet.anchoring().blockNumber()).isEqualTo(MINED.blockNumber());
        assertThat(fieldSheet.anchoring().minedAt()).isEqualTo(MINED.minedAt());
    }

    @Test
    void anUnchangedScanTheChainVouchesForIsIntact() {
        this.anchorAndMine();
        when(this.scanStore.fingerprint(any())).thenReturn(FIRST);
        when(this.blockchain.rootRecordedBy(TRANSACTION)).thenReturn(Optional.of(this.rootOfBoth()));

        ScanIntegrityResult integrity = this.integrityOf(this.first);

        assertThat(integrity.scanIntact()).isTrue();
        assertThat(integrity.anchorVerified()).isTrue();
    }

    @Test
    void aChangedScanIsNotIntact() {
        this.anchorAndMine();
        when(this.scanStore.fingerprint(any())).thenReturn(new ScanFingerprint("ff".repeat(32)));
        when(this.blockchain.rootRecordedBy(TRANSACTION)).thenReturn(Optional.of(this.rootOfBoth()));

        ScanIntegrityResult integrity = this.integrityOf(this.first);

        assertThat(integrity.scanIntact()).isFalse();
        assertThat(integrity.anchorVerified()).isTrue();
    }

    @Test
    void aRootTheChainDoesNotRecordVouchesForNothing() {
        this.anchorAndMine();
        when(this.scanStore.fingerprint(any())).thenReturn(FIRST);
        when(this.blockchain.rootRecordedBy(TRANSACTION)).thenReturn(Optional.of(new FingerprintRoot("ee".repeat(32))));

        ScanIntegrityResult integrity = this.integrityOf(this.first);

        assertThat(integrity.scanIntact()).isTrue();
        assertThat(integrity.anchorVerified()).isFalse();
    }

    @Test
    void anUnanchoredFieldSheetHasNothingOnTheChainToCheck() {
        when(this.scanStore.fingerprint(any())).thenReturn(FIRST);

        ScanIntegrityResult integrity = this.integrityOf(this.first);

        assertThat(integrity.scanIntact()).isTrue();
        assertThat(integrity.anchoring()).isNull();
        assertThat(integrity.anchorVerified()).isNull();
    }

    private void anchorAndMine() {
        this.anchor(List.of(new AnchoredFingerprint(this.first, FIRST), new AnchoredFingerprint(this.second, SECOND)));
        when(this.blockchain.progressOf(TRANSACTION)).thenReturn(Optional.of(MINED));
        this.track();
    }

    private FingerprintRoot rootOfBoth() {
        return this.fingerprintTree.rootOf(List.of(FIRST, SECOND));
    }

    private ScanIntegrityResult integrityOf(FieldSheetId fieldSheet) {
        return this.fieldSheetQueryService.integrity(new ScanIntegrityOfFieldSheet(fieldSheet.value(), null));
    }

    private void anchor(List<AnchoredFingerprint> fingerprints) {
        this.anchorBatchCommandService.anchor(new AnchorFingerprints(fingerprints));
        this.entityManager.flush();
    }

    private void track() {
        this.anchorBatchCommandService.track(new TrackAnchorBatches());
        this.entityManager.flush();
    }

    private List<AnchoredFingerprint> unanchoredFirstTwo() {
        return this.anchorBatchQueryService.unanchored(new UnanchoredFingerprints(2)).fingerprints().stream()
            .map(AnchoringIT::toAnchored)
            .toList();
    }

    private static AnchoredFingerprint toAnchored(UnanchoredFingerprintResult result) {
        return new AnchoredFingerprint(new FieldSheetId(result.fieldSheetId()), new ScanFingerprint(result.fingerprint()));
    }

    /** Saves and flushes, so the projections' SQL sees the field sheet within the test's transaction. */
    private FieldSheetId store(int number, ScanFingerprint fingerprint, LocalDateTime submitted) {
        FieldSheet fieldSheet = FieldSheet.reconstitute(
            new FieldSheetId(UUID.randomUUID()),
            new FieldSheetCode(number, new SubmissionYear(submitted.getYear())),
            new TaskCode("2025-2030-01-03-0032"),
            FieldSheetStatus.DELIVERED,
            null,
            List.of(),
            null,
            null,
            new ReadingProgress.NotRequested(),
            new FieldSheetScan(new ScanKey("field-sheets/%d.pdf".formatted(number)), 1024),
            fingerprint,
            new FieldAgentId(UUID.randomUUID()),
            new SubmissionDate(submitted),
            null,
            null
        );
        this.fieldSheetRepository.save(fieldSheet);
        this.entityManager.flush();
        return fieldSheet.getId();
    }
}
