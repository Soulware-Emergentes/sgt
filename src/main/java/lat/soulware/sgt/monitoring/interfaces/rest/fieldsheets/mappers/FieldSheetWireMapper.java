package lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.mappers;

import java.util.List;
import java.util.UUID;

import lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent.ApproveFieldSheet;
import lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent.RejectFieldSheet;
import lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent.RelinkFieldSheet;
import lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent.RequestFieldSheetReading;
import lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent.SubmitFieldSheet;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.criteria.FieldSheetById;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.criteria.FieldSheetsPage;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.criteria.ScanIntegrityOfFieldSheet;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.criteria.ScanOfFieldSheet;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.criteria.ScanUploadSlot;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.results.AnchoringResult;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.results.FieldSheetResult;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.results.FieldSheetsPageResult;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.results.ReadingResult;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.results.ScanIntegrityResult;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.results.ScanLinkResult;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.results.SupplyResult;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.EvaluationDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.MeasurementUnit;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.Quantity;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SecurementDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.Supply;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SupplyName;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.TaskCode;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.requests.ApproveFieldSheetRequest;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.requests.RelinkFieldSheetRequest;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.requests.SubmitFieldSheetRequest;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.requests.SupplyRequest;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.AnchoringResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.FieldSheetResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.FieldSheetSummaryResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.FieldSheetsPageResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.ReadingResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.ScanIntegrityResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.ScanLinkResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.SupplyResponse;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.people.publishedlanguage.BeneficiaryLegalDocument;
import lat.soulware.sgt.people.publishedlanguage.FieldAgentId;
import lat.soulware.sgt.people.publishedlanguage.GeneralManagementAssistantId;
import lat.soulware.sgt.people.publishedlanguage.LegalDocumentType;
import lat.soulware.sgt.shared.interfaces.rest.mappers.WireMapper;
import lat.soulware.sgt.shared.interfaces.rest.security.Caller;
import lat.soulware.sgt.shared.interfaces.rest.security.Role;

/** Converts what {@code FieldSheetController} receives and answers. */
public final class FieldSheetWireMapper implements WireMapper {

    private FieldSheetWireMapper() {
    }

    public static SubmitFieldSheet toSubmitFieldSheet(SubmitFieldSheetRequest request, Caller caller) {
        return new SubmitFieldSheet(
            new TaskCode(request.taskCode()),
            new ScanKey(request.scanKey()),
            new FieldAgentId(caller.actingAs(Role.FIELD_AGENT))
        );
    }

    public static ApproveFieldSheet toApproveFieldSheet(
        UUID fieldSheetId,
        ApproveFieldSheetRequest request,
        Caller caller
    ) {
        GeneralManagementAssistantId reviewer = new GeneralManagementAssistantId(
            caller.actingAs(Role.GENERAL_MANAGEMENT_ASSISTANT)
        );
        boolean statesSecurement = request.securementDate() != null;
        SecurementDate securementDate = statesSecurement
            ? new SecurementDate(request.securementDate())
            : null;
        List<Supply> usedSupplies = request.usedSupplies().stream()
            .map(FieldSheetWireMapper::toSupply)
            .toList();

        return new ApproveFieldSheet(
            new FieldSheetId(fieldSheetId),
            reviewer,
            new BeneficiaryLegalDocument(
                LegalDocumentType.valueOf(request.beneficiaryDocumentType()),
                request.beneficiaryDocumentNumber()
            ),
            usedSupplies,
            new EvaluationDate(request.evaluationDate()),
            securementDate
        );
    }

    public static RejectFieldSheet toRejectFieldSheet(UUID fieldSheetId, Caller caller) {
        return new RejectFieldSheet(
            new FieldSheetId(fieldSheetId),
            new GeneralManagementAssistantId(caller.actingAs(Role.GENERAL_MANAGEMENT_ASSISTANT))
        );
    }

    /** Only a general management assistant requests a reading, so the caller must act as one. */
    public static RequestFieldSheetReading toRequestFieldSheetReading(UUID fieldSheetId, Caller caller) {
        caller.actingAs(Role.GENERAL_MANAGEMENT_ASSISTANT);
        return new RequestFieldSheetReading(new FieldSheetId(fieldSheetId));
    }

    public static RelinkFieldSheet toRelinkFieldSheet(UUID fieldSheetId, RelinkFieldSheetRequest request) {
        return new RelinkFieldSheet(new FieldSheetId(fieldSheetId), new TaskCode(request.taskCode()));
    }

    /**
     * Whose field sheets the caller may read. A general management assistant reads every field sheet,
     * as they review them; a field agent only those they submitted.
     *
     * @param caller who is asking
     * @return the field agent whose field sheets to read, null for anyone's
     * @throws lat.soulware.sgt.shared.domain.model.exceptions.NotActingAsRoleException if the caller
     *     acts in neither role
     */
    public static UUID submitterSeenBy(Caller caller) {
        boolean seesEveryFieldSheet = caller.actsAs(Role.GENERAL_MANAGEMENT_ASSISTANT);

        return seesEveryFieldSheet
            ? null
            : caller.actingAs(Role.FIELD_AGENT);
    }

    /** Blank filters, as a table sends an emptied field, match everything like absent ones. */
    public static FieldSheetsPage toFieldSheetsPage(
        Caller caller,
        String status,
        String code,
        String taskCode,
        String submittedFrom,
        String submittedTo,
        String sort,
        String direction,
        int page,
        int size
    ) {
        return new FieldSheetsPage(
            FieldSheetWireMapper.blankToNull(status),
            FieldSheetWireMapper.blankToNull(code),
            FieldSheetWireMapper.blankToNull(taskCode),
            FieldSheetWireMapper.blankToNull(submittedFrom),
            FieldSheetWireMapper.blankToNull(submittedTo),
            sort,
            direction,
            page,
            size,
            FieldSheetWireMapper.submitterSeenBy(caller)
        );
    }

    /** @see #submitterSeenBy for whose field sheet the caller may read */
    public static FieldSheetById toFieldSheetById(UUID fieldSheetId, Caller caller) {
        return new FieldSheetById(fieldSheetId, FieldSheetWireMapper.submitterSeenBy(caller));
    }

    /** @see #submitterSeenBy for whose field sheet's scan the caller may download */
    public static ScanOfFieldSheet toScanOfFieldSheet(UUID fieldSheetId, Caller caller) {
        return new ScanOfFieldSheet(fieldSheetId, FieldSheetWireMapper.submitterSeenBy(caller));
    }

    public static ScanUploadSlot toScanUploadSlot() {
        return new ScanUploadSlot();
    }

    public static FieldSheetsPageResponse toFieldSheetsPageResponse(FieldSheetsPageResult result) {
        List<FieldSheetSummaryResponse> content = result.content().stream()
            .map(fieldSheet -> new FieldSheetSummaryResponse(
                fieldSheet.id(),
                fieldSheet.code(),
                fieldSheet.taskCode(),
                fieldSheet.status(),
                fieldSheet.submittedBy(),
                fieldSheet.submissionDate()
            ))
            .toList();

        return new FieldSheetsPageResponse(
            content,
            result.totalPages(),
            result.totalElements(),
            result.actualPage(),
            result.pageSize()
        );
    }

    public static FieldSheetResponse toFieldSheetResponse(FieldSheetResult result) {
        List<SupplyResponse> usedSupplies = toSupplyResponses(result.usedSupplies());
        ReadingResult reading = result.reading();
        boolean isRead = reading != null;
        ReadingResponse readingResponse = isRead
            ? new ReadingResponse(
                reading.beneficiaryDocumentType(),
                reading.beneficiaryDocumentNumber(),
                toSupplyResponses(reading.usedSupplies()),
                reading.evaluationDate(),
                reading.securementDate()
            )
            : null;

        return new FieldSheetResponse(
            result.id(),
            result.code(),
            result.taskCode(),
            result.status(),
            result.beneficiaryDocumentType(),
            result.beneficiaryDocumentNumber(),
            usedSupplies,
            result.evaluationDate(),
            result.securementDate(),
            result.readingStatus(),
            result.readingAttempts(),
            readingResponse,
            result.scanFingerprint(),
            toAnchoringResponse(result.anchoring()),
            result.submittedBy(),
            result.submissionDate(),
            result.reviewedBy(),
            result.reviewDate()
        );
    }

    /** @see #submitterSeenBy for whose field sheet's scan the caller may check */
    public static ScanIntegrityOfFieldSheet toScanIntegrityOfFieldSheet(UUID fieldSheetId, Caller caller) {
        return new ScanIntegrityOfFieldSheet(fieldSheetId, FieldSheetWireMapper.submitterSeenBy(caller));
    }

    public static ScanIntegrityResponse toScanIntegrityResponse(ScanIntegrityResult result) {
        return new ScanIntegrityResponse(
            result.recordedFingerprint(),
            result.currentFingerprint(),
            result.scanIntact(),
            toAnchoringResponse(result.anchoring()),
            result.anchorVerified()
        );
    }

    public static ScanLinkResponse toScanLinkResponse(ScanLinkResult result) {
        return new ScanLinkResponse(result.key(), result.url(), result.expiresAt());
    }

    private static AnchoringResponse toAnchoringResponse(AnchoringResult anchoring) {
        boolean isAnchored = anchoring != null;
        return isAnchored
            ? new AnchoringResponse(
                anchoring.status(),
                anchoring.transactionHash(),
                anchoring.chainId(),
                anchoring.blockNumber(),
                anchoring.minedAt()
            )
            : null;
    }

    private static List<SupplyResponse> toSupplyResponses(List<SupplyResult> supplies) {
        return supplies.stream()
            .map(supply -> new SupplyResponse(supply.name(), supply.amount(), supply.unit()))
            .toList();
    }

    private static String blankToNull(String value) {
        boolean isBlank = value == null || value.isBlank();
        return isBlank ? null : value;
    }

    private static Supply toSupply(SupplyRequest request) {
        return new Supply(
            new SupplyName(request.name()),
            new Quantity(request.amount(), MeasurementUnit.valueOf(request.unit()))
        );
    }
}
