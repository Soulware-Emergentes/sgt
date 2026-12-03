package lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;

import lat.soulware.sgt.monitoring.application.commands.fieldsheets.FieldSheetCommandService;
import lat.soulware.sgt.monitoring.application.queries.fieldsheets.FieldSheetQueryService;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.mappers.FieldSheetWireMapper;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.requests.ApproveFieldSheetRequest;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.requests.RelinkFieldSheetRequest;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.requests.SubmitFieldSheetRequest;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.FieldSheetResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.FieldSheetsPageResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.ScanIntegrityResponse;
import lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses.ScanLinkResponse;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.shared.interfaces.rest.security.Caller;

/**
 * Field sheets, from the field agent's upload to the assistant's review. The scanned PDF goes
 * straight to the object store through a signed link; the field sheet is then submitted with the
 * key it was uploaded under.
 *
 * <p>Submitting, approving and rejecting take the {@link Caller} the request's token names. Who submits
 * or reviews is that caller, never a field of the body, refused when not acting in the role recorded.
 * Reading takes it too: a general management assistant reads every field sheet, a field agent only
 * those they submitted, and another agent's answers as not found.
 *
 * <p>Submitting answers with the field sheet it created, and approving, rejecting and relinking with
 * the field sheet as it stands afterward.
 */
@RestController
@RequestMapping("/api/v1")
public class FieldSheetController {

    private final FieldSheetCommandService fieldSheetCommandService;
    private final FieldSheetQueryService fieldSheetQueryService;

    public FieldSheetController(
        FieldSheetCommandService fieldSheetCommandService,
        FieldSheetQueryService fieldSheetQueryService
    ) {
        this.fieldSheetCommandService = fieldSheetCommandService;
        this.fieldSheetQueryService = fieldSheetQueryService;
    }

    @Operation(summary = "Returns a signed link to upload a field sheet scan to")
    @PostMapping("/field-sheets/scan-uploads")
    public ScanLinkResponse scanUpload() {
        return FieldSheetWireMapper.toScanLinkResponse(
            this.fieldSheetQueryService.uploadSlot(FieldSheetWireMapper.toScanUploadSlot())
        );
    }

    @Operation(summary = "Submits a field sheet for a task and returns it")
    @PostMapping("/field-sheets")
    @ResponseStatus(HttpStatus.CREATED)
    public FieldSheetResponse submit(@RequestBody SubmitFieldSheetRequest request, Caller caller) {
        FieldSheetId submitted = this.fieldSheetCommandService.submit(
            FieldSheetWireMapper.toSubmitFieldSheet(request, caller)
        );

        return this.fieldSheet(submitted.value(), caller);
    }

    /**
     * One page of field sheets for a table: every filter optional, newest submission first unless
     * sorted otherwise.
     */
    @Operation(summary = "Returns a paginated set of field sheets")
    @GetMapping("/field-sheets")
    public FieldSheetsPageResponse page(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String code,
        @RequestParam(required = false) String taskCode,
        @RequestParam(required = false) String submittedFrom,
        @RequestParam(required = false) String submittedTo,
        @RequestParam(defaultValue = "submittedAt") String sort,
        @RequestParam(defaultValue = "desc") String direction,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        Caller caller
    ) {
        return FieldSheetWireMapper.toFieldSheetsPageResponse(this.fieldSheetQueryService.page(
            FieldSheetWireMapper.toFieldSheetsPage(
                caller,
                status,
                code,
                taskCode,
                submittedFrom,
                submittedTo,
                sort,
                direction,
                page,
                size
            )
        ));
    }

    @Operation(summary = "Returns a field sheet by its id")
    @GetMapping("/field-sheets/{fieldSheetId}")
    public FieldSheetResponse fieldSheet(@PathVariable UUID fieldSheetId, Caller caller) {
        return FieldSheetWireMapper.toFieldSheetResponse(
            this.fieldSheetQueryService.byId(FieldSheetWireMapper.toFieldSheetById(fieldSheetId, caller))
        );
    }

    @Operation(summary = "Returns a signed link to download the scan of a field sheet")
    @GetMapping("/field-sheets/{fieldSheetId}/scan")
    public ScanLinkResponse scan(@PathVariable UUID fieldSheetId, Caller caller) {
        return FieldSheetWireMapper.toScanLinkResponse(
            this.fieldSheetQueryService.scan(FieldSheetWireMapper.toScanOfFieldSheet(fieldSheetId, caller))
        );
    }

    /**
     * Fingerprints the scan as the store holds it now, against the fingerprint taken as it was
     * submitted and, once anchored, the root the blockchain recorded for it.
     */
    @Operation(summary = "Checks whether a field sheet's scan is still the one submitted, and whether the blockchain vouches for it")
    @GetMapping("/field-sheets/{fieldSheetId}/integrity")
    public ScanIntegrityResponse integrity(@PathVariable UUID fieldSheetId, Caller caller) {
        return FieldSheetWireMapper.toScanIntegrityResponse(
            this.fieldSheetQueryService.integrity(FieldSheetWireMapper.toScanIntegrityOfFieldSheet(fieldSheetId, caller))
        );
    }

    @Operation(summary = "Approves a delivered field sheet and returns it")
    @PostMapping("/field-sheets/{fieldSheetId}/approval")
    public FieldSheetResponse approve(
        @PathVariable UUID fieldSheetId,
        @RequestBody ApproveFieldSheetRequest request,
        Caller caller
    ) {
        this.fieldSheetCommandService.approve(FieldSheetWireMapper.toApproveFieldSheet(fieldSheetId, request, caller));

        return this.fieldSheet(fieldSheetId, caller);
    }

    @Operation(summary = "Rejects a delivered field sheet and returns it")
    @PostMapping("/field-sheets/{fieldSheetId}/rejection")
    public FieldSheetResponse reject(@PathVariable UUID fieldSheetId, Caller caller) {
        this.fieldSheetCommandService.reject(FieldSheetWireMapper.toRejectFieldSheet(fieldSheetId, caller));

        return this.fieldSheet(fieldSheetId, caller);
    }

    @Operation(summary = "Starts a field sheet's reading by hand, when it failed or was never requested, and returns the field sheet")
    @PostMapping("/field-sheets/{fieldSheetId}/reading")
    public FieldSheetResponse requestReading(@PathVariable UUID fieldSheetId, Caller caller) {
        this.fieldSheetCommandService.requestReading(FieldSheetWireMapper.toRequestFieldSheetReading(fieldSheetId, caller));

        return this.fieldSheet(fieldSheetId, caller);
    }

    @Operation(summary = "Relinks a field sheet to another task and returns it")
    @PostMapping("/field-sheets/{fieldSheetId}/relink")
    public FieldSheetResponse relink(
        @PathVariable UUID fieldSheetId,
        @RequestBody RelinkFieldSheetRequest request,
        Caller caller
    ) {
        this.fieldSheetCommandService.relink(FieldSheetWireMapper.toRelinkFieldSheet(fieldSheetId, request));

        return this.fieldSheet(fieldSheetId, caller);
    }
}
