package lat.soulware.sgt.monitoring.domain.model.aggregates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import lat.soulware.sgt.monitoring.domain.model.events.FieldSheetReadingStarted;
import lat.soulware.sgt.monitoring.domain.model.events.FieldSheetRejected;
import lat.soulware.sgt.monitoring.domain.model.events.FieldSheetSubmitted;
import lat.soulware.sgt.monitoring.domain.model.exceptions.AlteredScanException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.FieldSheetAlreadyReviewedException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.FieldSheetNotDeliveredException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.FieldSheetNotSubmittedException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.FieldSheetNumbersExhaustedException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.InvalidReadingAttemptsException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingReadingException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.InvalidTaskCodeException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingBeneficiaryException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.MissingScanFingerprintException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.ReadingNotRequestableException;
import lat.soulware.sgt.monitoring.domain.model.exceptions.ReviewerIsSubmitterException;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.EvaluationDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetCode;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetReading;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetScan;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetStatus;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReadingOutcome;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReadingProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReviewDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SubmissionDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SubmissionYear;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.TaskCode;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetApproved;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.people.publishedlanguage.BeneficiaryLegalDocument;
import lat.soulware.sgt.people.publishedlanguage.FieldAgentId;
import lat.soulware.sgt.people.publishedlanguage.GeneralManagementAssistantId;
import lat.soulware.sgt.people.publishedlanguage.LegalDocumentType;
import lat.soulware.sgt.shared.domain.model.events.DomainEvent;

/**
 * Covers what a field sheet announces at each step, since each announcement moves its poi task on:
 * the submission delivers it, an approval completes it, and a rejection puts it back. Only a field
 * sheet whose delivery poi accepted is reviewed, and one poi refused is voided.
 */
class FieldSheetTest {

    private static final LocalDateTime SUBMITTED_ON = LocalDateTime.of(2026, 9, 1, 10, 0);
    private static final BeneficiaryLegalDocument BENEFICIARY = new BeneficiaryLegalDocument(LegalDocumentType.DNI, "12345678");
    private static final TaskCode OTHER_TASK = new TaskCode("2025-2030-01-03-0033");
    private static final GeneralManagementAssistantId REVIEWER = new GeneralManagementAssistantId(UUID.randomUUID());
    private static final FieldSheetReading READING = new FieldSheetReading(BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null);
    private static final ScanFingerprint FINGERPRINT = new ScanFingerprint("a".repeat(64));

    @Test
    void submittingAnnouncesTheSubmittedFieldSheet() {
        FieldSheet fieldSheet = submitted();

        List<DomainEvent> events = fieldSheet.pullDomainEvents();
        assertEquals(2, events.size());
        FieldSheetSubmitted submitted = assertInstanceOf(FieldSheetSubmitted.class, events.getFirst());
        assertEquals(fieldSheet.getId(), submitted.fieldSheetId());
    }

    @Test
    void theYearsFirstFieldSheetIsNumberedOne() {
        assertEquals("FI-0001-2026", submitted().getCode().value());
    }

    @Test
    void aFieldSheetIsNumberedAfterTheYearsLast() {
        FieldSheet last = reconstitutedAs(new FieldSheetCode(41, new SubmissionYear(2026)));

        assertEquals("FI-0042-2026", submittedOn(SUBMITTED_ON, Optional.of(last)).getCode().value());
    }

    @Test
    void aYearPastItsLastNumberTakesNoMoreFieldSheets() {
        FieldSheet last = reconstitutedAs(new FieldSheetCode(9999, new SubmissionYear(2026)));

        assertThrows(
            FieldSheetNumbersExhaustedException.class,
            () -> submittedOn(SUBMITTED_ON, Optional.of(last))
        );
    }

    @Test
    void approvingAnnouncesTheApprovedFieldSheet() {
        FieldSheet fieldSheet = reviewable();

        fieldSheet.approve(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)), BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null, FINGERPRINT);

        List<DomainEvent> events = fieldSheet.pullDomainEvents();
        assertEquals(1, events.size());
        FieldSheetApproved approved = assertInstanceOf(FieldSheetApproved.class, events.getFirst());
        assertEquals(fieldSheet.getId(), approved.fieldSheetId());
    }

    @Test
    void aScanChangedSinceItsSubmissionIsNotApproved() {
        FieldSheet fieldSheet = reviewable();
        ScanFingerprint changed = new ScanFingerprint("f".repeat(64));

        assertThrows(
            AlteredScanException.class,
            () -> fieldSheet.approve(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)), BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null, changed)
        );
        assertEquals(FieldSheetStatus.DELIVERED, fieldSheet.getStatus());
    }

    @Test
    void aFieldSheetSubmittedBeforeScansWereFingerprintedIsApprovedUnchecked() {
        FieldSheet fieldSheet = FieldSheet.reconstitute(
            new FieldSheetId(UUID.randomUUID()),
            FieldSheetCode.parse("FI-0001-2026"),
            new TaskCode("2025-2030-01-03-0032"),
            FieldSheetStatus.DELIVERED,
            null,
            List.of(),
            null,
            null,
            new ReadingProgress.NotRequested(),
            new FieldSheetScan(new ScanKey("field-sheets/scan.pdf"), 1024),
            null,
            new FieldAgentId(UUID.randomUUID()),
            new SubmissionDate(SUBMITTED_ON),
            null,
            null
        );

        fieldSheet.approve(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)), BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null, FINGERPRINT);

        assertEquals(FieldSheetStatus.APPROVED, fieldSheet.getStatus());
    }

    @Test
    void aFieldSheetIsSubmittedWithItsScanFingerprint() {
        assertThrows(MissingScanFingerprintException.class, () -> FieldSheet.submit(
            new FieldSheetId(UUID.randomUUID()),
            new TaskCode("2025-2030-01-03-0032"),
            new FieldSheetScan(new ScanKey("field-sheets/scan.pdf"), 1024),
            null,
            new FieldAgentId(UUID.randomUUID()),
            new SubmissionDate(SUBMITTED_ON),
            Optional.empty()
        ));
    }

    @Test
    void rejectingAnnouncesTheRejectedFieldSheet() {
        FieldSheet fieldSheet = reviewable();

        fieldSheet.reject(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)));

        List<DomainEvent> events = fieldSheet.pullDomainEvents();
        assertEquals(1, events.size());
        assertInstanceOf(FieldSheetRejected.class, events.getFirst());
    }

    @Test
    void aFieldSheetIsReviewedOnlyOncePoiAcceptsItsDelivery() {
        FieldSheet fieldSheet = submitted();

        assertThrows(FieldSheetNotDeliveredException.class, () -> fieldSheet.approve(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)), BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null, FINGERPRINT));
        assertThrows(FieldSheetNotDeliveredException.class, () -> fieldSheet.reject(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1))));
    }

    @Test
    void aRefusedDeliveryVoidsTheSubmission() {
        FieldSheet fieldSheet = submitted();

        fieldSheet.recordDeliveryRefused();

        assertEquals(FieldSheetStatus.VOIDED, fieldSheet.getStatus());
        assertThrows(FieldSheetNotDeliveredException.class, () -> fieldSheet.approve(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)), BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null, FINGERPRINT));
    }

    @Test
    void recordingTheSameAnswerAgainChangesNothing() {
        FieldSheet fieldSheet = submitted();
        fieldSheet.recordDeliveryAccepted();

        fieldSheet.recordDeliveryAccepted();

        assertEquals(FieldSheetStatus.DELIVERED, fieldSheet.getStatus());
    }

    @Test
    void poiAnswersADeliveryOnce() {
        FieldSheet fieldSheet = submitted();
        fieldSheet.recordDeliveryAccepted();

        assertThrows(FieldSheetNotSubmittedException.class, fieldSheet::recordDeliveryRefused);
    }

    @Test
    void submittingStartsReadingTheScan() {
        FieldSheet fieldSheet = submitted();

        assertEquals(new ReadingProgress.Started(1), fieldSheet.getReadingProgress());
        FieldSheetReadingStarted started = assertInstanceOf(FieldSheetReadingStarted.class, fieldSheet.pullDomainEvents().getLast());
        assertEquals(fieldSheet.getId(), started.fieldSheetId());
        assertEquals(fieldSheet.getScan().key(), started.scanKey());
        assertTrue(fieldSheet.getReading().isEmpty());
    }

    @Test
    void poiAnsweringTheDeliveryStartsNoOtherReading() {
        FieldSheet accepted = submitted();
        FieldSheet refused = submitted();
        accepted.pullDomainEvents();
        refused.pullDomainEvents();

        accepted.recordDeliveryAccepted();
        refused.recordDeliveryRefused();

        assertTrue(accepted.pullDomainEvents().isEmpty());
        assertTrue(refused.pullDomainEvents().isEmpty());
        assertEquals(new ReadingProgress.Started(1), accepted.getReadingProgress());
    }

    @Test
    void aReadScanFinishesTheReading() {
        FieldSheet fieldSheet = reviewable();

        fieldSheet.recordReadingAttempt(new ReadingOutcome(READING));

        assertEquals(new ReadingProgress.Done(READING), fieldSheet.getReadingProgress());
        assertEquals(Optional.of(READING), fieldSheet.getReading());
    }

    @Test
    void aFailedAttemptStartsTheNextOne() {
        FieldSheet fieldSheet = reviewable();

        fieldSheet.recordReadingAttempt(ReadingOutcome.failure());

        assertEquals(new ReadingProgress.Started(2), fieldSheet.getReadingProgress());
        assertInstanceOf(FieldSheetReadingStarted.class, fieldSheet.pullDomainEvents().getFirst());
        assertTrue(fieldSheet.getReading().isEmpty());
    }

    @Test
    void theReadingFailsOnceEveryAttemptHas() {
        FieldSheet fieldSheet = reviewable();

        for (int attempt = 1; attempt <= FieldSheet.MAX_READING_ATTEMPTS; attempt++) {
            fieldSheet.recordReadingAttempt(ReadingOutcome.failure());
        }

        assertEquals(new ReadingProgress.Failed(), fieldSheet.getReadingProgress());
        assertTrue(fieldSheet.getReading().isEmpty());
    }

    @Test
    void aFailedReadingIsRequestedAgainByHand() {
        FieldSheet fieldSheet = failedReading();

        fieldSheet.requestReading();

        assertEquals(new ReadingProgress.Started(1), fieldSheet.getReadingProgress());
        assertInstanceOf(FieldSheetReadingStarted.class, fieldSheet.pullDomainEvents().getLast());
    }

    @Test
    void aReadingUnderWayOrDoneIsNotRequested() {
        FieldSheet underWay = reviewable();
        FieldSheet done = reviewable();
        done.recordReadingAttempt(new ReadingOutcome(READING));

        assertThrows(ReadingNotRequestableException.class, underWay::requestReading);
        assertThrows(ReadingNotRequestableException.class, done::requestReading);
    }

    @Test
    void aFieldSheetSubmittedBeforeScansWereReadIsReadOnRequest() {
        FieldSheet fieldSheet = reconstitutedAs(new FieldSheetCode(7, new SubmissionYear(2026)));

        fieldSheet.requestReading();

        assertEquals(new ReadingProgress.Started(1), fieldSheet.getReadingProgress());
        assertInstanceOf(FieldSheetReadingStarted.class, fieldSheet.pullDomainEvents().getFirst());
    }

    @Test
    void anOutcomeOfAReadingNotUnderWayChangesNothing() {
        FieldSheet fieldSheet = reviewable();
        fieldSheet.recordReadingAttempt(new ReadingOutcome(READING));

        fieldSheet.recordReadingAttempt(ReadingOutcome.failure());
        fieldSheet.recordReadingAttempt(new ReadingOutcome(FieldSheetReading.nothingRead()));

        assertEquals(Optional.of(READING), fieldSheet.getReading());
    }

    @Test
    void aReadingLeavesWhatTheReviewConfirmsUntouched() {
        FieldSheet fieldSheet = reviewable();

        fieldSheet.recordReadingAttempt(new ReadingOutcome(READING));

        assertNull(fieldSheet.getBeneficiaryLegalDocument());
        assertNull(fieldSheet.getEvaluationDate());
        assertEquals(FieldSheetStatus.DELIVERED, fieldSheet.getStatus());
    }

    @Test
    void aReadingFinishedAfterTheReviewIsStillKept() {
        FieldSheet fieldSheet = reviewable();
        fieldSheet.reject(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)));

        fieldSheet.recordReadingAttempt(new ReadingOutcome(READING));

        assertEquals(Optional.of(READING), fieldSheet.getReading());
        assertEquals(FieldSheetStatus.REJECTED, fieldSheet.getStatus());
    }

    @Test
    void aDoneReadingHoldsWhatWasRead() {
        assertThrows(MissingReadingException.class, () -> new ReadingProgress.Done(null));
    }

    @Test
    void aStartedReadingCountsAtLeastOneAttempt() {
        assertThrows(InvalidReadingAttemptsException.class, () -> new ReadingProgress.Started(0));
    }

    @Test
    void aReviewedFieldSheetIsNotReviewedAgain() {
        FieldSheet fieldSheet = reviewable();
        fieldSheet.approve(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)), BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null, FINGERPRINT);

        assertThrows(FieldSheetAlreadyReviewedException.class, () -> fieldSheet.reject(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1))));
    }

    @Test
    void aFieldSheetIsSubmittedForATask() {
        FieldSheet fieldSheet = submitted();

        assertEquals(new TaskCode("2025-2030-01-03-0032"), fieldSheet.getTaskCode());
    }

    @Test
    void aTaskCodeHasPoisShape() {
        assertThrows(InvalidTaskCodeException.class, () -> new TaskCode("2025-2030-01-03-32"));
    }

    @Test
    void aSubmittedFieldSheetHoldsNoEvaluationYet() {
        FieldSheet fieldSheet = submitted();

        assertNull(fieldSheet.getBeneficiaryLegalDocument());
        assertTrue(fieldSheet.getUsedSupplies().isEmpty());
    }

    @Test
    void approvingStoresWhatTheReviewerConfirmed() {
        FieldSheet fieldSheet = reviewable();

        fieldSheet.approve(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)), BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null, FINGERPRINT);

        assertEquals(BENEFICIARY, fieldSheet.getBeneficiaryLegalDocument());
        assertEquals(new EvaluationDate(SUBMITTED_ON.minusDays(1)), fieldSheet.getEvaluationDate());
    }

    @Test
    void anApprovalConfirmsTheBeneficiary() {
        FieldSheet fieldSheet = reviewable();

        assertThrows(
            MissingBeneficiaryException.class,
            () -> fieldSheet.approve(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)), null, List.of(), new EvaluationDate(SUBMITTED_ON), null, FINGERPRINT)
        );
        assertEquals(FieldSheetStatus.DELIVERED, fieldSheet.getStatus());
    }

    @Test
    void aDeliveredFieldSheetIsRelinkedToAnotherTask() {
        FieldSheet fieldSheet = reviewable();

        fieldSheet.relinkTo(OTHER_TASK);

        assertEquals(OTHER_TASK, fieldSheet.getTaskCode());
    }

    @Test
    void onlyAFieldSheetUnderReviewIsRelinked() {
        FieldSheet submitted = submitted();
        FieldSheet approved = reviewable();
        approved.approve(REVIEWER, new ReviewDate(SUBMITTED_ON.plusDays(1)), BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null, FINGERPRINT);

        assertThrows(FieldSheetNotDeliveredException.class, () -> submitted.relinkTo(OTHER_TASK));
        assertThrows(FieldSheetAlreadyReviewedException.class, () -> approved.relinkTo(OTHER_TASK));
    }

    /** A field sheet poi accepted, whose submission was already announced, so only what follows shows. */
    @Test
    void nobodyReviewsTheirOwnSubmission() {
        FieldSheet fieldSheet = reviewable();
        GeneralManagementAssistantId submitterAsReviewer =
            new GeneralManagementAssistantId(fieldSheet.getSubmittedBy().value());

        assertThrows(ReviewerIsSubmitterException.class, () -> fieldSheet.reject(submitterAsReviewer, new ReviewDate(SUBMITTED_ON.plusDays(1))));
        assertThrows(ReviewerIsSubmitterException.class, () -> fieldSheet.approve(submitterAsReviewer, new ReviewDate(SUBMITTED_ON.plusDays(1)), BENEFICIARY, List.of(), new EvaluationDate(SUBMITTED_ON.minusDays(1)), null, FINGERPRINT));
    }

    private static FieldSheet reviewable() {
        FieldSheet fieldSheet = submitted();
        fieldSheet.recordDeliveryAccepted();
        fieldSheet.pullDomainEvents();
        return fieldSheet;
    }

    /** A field sheet poi accepted, whose every reading attempt failed. */
    private static FieldSheet failedReading() {
        FieldSheet fieldSheet = reviewable();
        for (int attempt = 1; attempt <= FieldSheet.MAX_READING_ATTEMPTS; attempt++) {
            fieldSheet.recordReadingAttempt(ReadingOutcome.failure());
        }
        fieldSheet.pullDomainEvents();
        return fieldSheet;
    }

    private static FieldSheet submitted() {
        return submittedOn(SUBMITTED_ON, Optional.empty());
    }

    private static FieldSheet submittedOn(LocalDateTime submissionDate, Optional<FieldSheet> lastOfYear) {
        return FieldSheet.submit(
            new FieldSheetId(UUID.randomUUID()),
            new TaskCode("2025-2030-01-03-0032"),
            new FieldSheetScan(new ScanKey("field-sheets/scan.pdf"), 1024),
            FINGERPRINT,
            new FieldAgentId(UUID.randomUUID()),
            new SubmissionDate(submissionDate),
            lastOfYear
        );
    }

    private static FieldSheet reconstitutedAs(FieldSheetCode code) {
        return FieldSheet.reconstitute(
            new FieldSheetId(UUID.randomUUID()),
            code,
            new TaskCode("2025-2030-01-03-0032"),
            FieldSheetStatus.SUBMITTED,
            null,
            List.of(),
            null,
            null,
            new ReadingProgress.NotRequested(),
            new FieldSheetScan(new ScanKey("field-sheets/scan.pdf"), 1024),
            FINGERPRINT,
            new FieldAgentId(UUID.randomUUID()),
            new SubmissionDate(SUBMITTED_ON),
            null,
            null
        );
    }
}
