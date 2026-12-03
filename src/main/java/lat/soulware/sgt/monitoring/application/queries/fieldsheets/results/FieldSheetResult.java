package lat.soulware.sgt.monitoring.application.queries.fieldsheets.results;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lat.soulware.sgt.shared.application.queries.results.QueryResult;

/**
 * One field sheet, with what its review confirmed so far.
 *
 * @param id                        the field sheet's identity
 * @param code                      the field sheet's code, such as FI-0032-2026
 * @param taskCode                  the poi task it is linked to
 * @param status                    where it stands, by name
 * @param beneficiaryDocumentType   the evaluated beneficiary's document type, null until approved
 * @param beneficiaryDocumentNumber the evaluated beneficiary's document number, null until approved
 * @param usedSupplies              the inputs used, empty until approved
 * @param evaluationDate            when the evaluation took place, null until approved
 * @param securementDate            the securement date, null until approved or when none is stated
 * @param readingStatus             where the automatic reading of its scan stands: NONE, STARTED, DONE
 *                                  or FAILED
 * @param readingAttempts           the tries made so far while the reading is STARTED, null otherwise
 * @param reading                   what its scan was read to say, present only once the reading is DONE
 * @param scanFingerprint           its scan's fingerprint taken as it was submitted, null when submitted
 *                                  before scans were fingerprinted
 * @param anchoring                 the anchoring of that fingerprint on the blockchain, null until a
 *                                  batch anchors it
 * @param submittedBy               the field agent who submitted it
 * @param submissionDate            when it was submitted
 * @param reviewedBy                who reviewed it, null until reviewed
 * @param reviewDate                when it was reviewed, null until reviewed
 */
public record FieldSheetResult(
    UUID id,
    String code,
    String taskCode,
    String status,
    String beneficiaryDocumentType,
    String beneficiaryDocumentNumber,
    List<SupplyResult> usedSupplies,
    LocalDateTime evaluationDate,
    LocalDateTime securementDate,
    String readingStatus,
    Integer readingAttempts,
    ReadingResult reading,
    String scanFingerprint,
    AnchoringResult anchoring,
    UUID submittedBy,
    LocalDateTime submissionDate,
    UUID reviewedBy,
    LocalDateTime reviewDate
) implements QueryResult {

    public FieldSheetResult {
        usedSupplies = List.copyOf(usedSupplies);
    }
}
