package lat.soulware.sgt.monitoring.domain.model.aggregates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import lat.soulware.sgt.monitoring.domain.model.exceptions.DuplicateAnchoredFieldSheetException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.EmptyAnchorBatchException;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorBatchId;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchorTransaction;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoredFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.AnchoringProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FingerprintRoot;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.TransactionHash;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;

class AnchorBatchTest {

    private static final Instant SENT_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final FingerprintRoot ROOT = new FingerprintRoot("b".repeat(64));
    private static final AnchorTransaction TRANSACTION = new AnchorTransaction(new TransactionHash("0x" + "c".repeat(64)), 31337);
    private static final AnchoringProgress.Confirmed MINED = new AnchoringProgress.Confirmed(12, SENT_AT.plusSeconds(12));

    @Test
    void aBatchIsSentWaitingToBeMined() {
        AnchorBatch batch = sent();

        assertInstanceOf(AnchoringProgress.Sent.class, batch.getProgress());
    }

    @Test
    void aBatchAnchorsSomething() {
        assertThrows(EmptyAnchorBatchException.class, () -> sentWith(List.of()));
    }

    @Test
    void aBatchAnchorsEachFieldSheetOnce() {
        FieldSheetId fieldSheet = new FieldSheetId(UUID.randomUUID());
        List<AnchoredFingerprint> twice = List.of(
            new AnchoredFingerprint(fieldSheet, new ScanFingerprint("a".repeat(64))),
            new AnchoredFingerprint(fieldSheet, new ScanFingerprint("d".repeat(64)))
        );

        assertThrows(DuplicateAnchoredFieldSheetException.class, () -> sentWith(twice));
    }

    @Test
    void aMinedTransactionConfirmsTheBatch() {
        AnchorBatch batch = sent();

        batch.recordProgress(MINED);

        assertEquals(MINED, batch.getProgress());
    }

    @Test
    void aRevertedTransactionFailsTheBatch() {
        AnchorBatch batch = sent();

        batch.recordProgress(new AnchoringProgress.Failed());

        assertInstanceOf(AnchoringProgress.Failed.class, batch.getProgress());
    }

    @Test
    void aBatchNoLongerSentKeepsWhereItStands() {
        AnchorBatch batch = sent();
        batch.recordProgress(MINED);

        batch.recordProgress(new AnchoringProgress.Failed());
        batch.recordUnknownToChain(SENT_AT.plus(AnchorBatch.DROP_AFTER).plusSeconds(1));

        assertEquals(MINED, batch.getProgress());
    }

    @Test
    void aTransactionTheChainDoesNotKnowYetIsWaitedFor() {
        AnchorBatch batch = sent();

        batch.recordUnknownToChain(SENT_AT.plus(AnchorBatch.DROP_AFTER));

        assertInstanceOf(AnchoringProgress.Sent.class, batch.getProgress());
    }

    @Test
    void aTransactionTheChainStillDoesNotKnowWasDropped() {
        AnchorBatch batch = sent();

        batch.recordUnknownToChain(SENT_AT.plus(AnchorBatch.DROP_AFTER).plusSeconds(1));

        assertInstanceOf(AnchoringProgress.Failed.class, batch.getProgress());
    }

    private static AnchorBatch sent() {
        return sentWith(List.of(new AnchoredFingerprint(
            new FieldSheetId(UUID.randomUUID()),
            new ScanFingerprint("a".repeat(64))
        )));
    }

    private static AnchorBatch sentWith(List<AnchoredFingerprint> fingerprints) {
        return AnchorBatch.send(new AnchorBatchId(UUID.randomUUID()), fingerprints, ROOT, TRANSACTION, SENT_AT);
    }
}
