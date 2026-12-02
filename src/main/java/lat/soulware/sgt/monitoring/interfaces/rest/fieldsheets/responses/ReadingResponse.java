package lat.soulware.sgt.monitoring.interfaces.rest.fieldsheets.responses;

import java.time.LocalDateTime;
import java.util.List;

/**
 * What a field sheet's scan was read to say, as the suggestion its reviewer starts from. Whatever
 * could not be made out of the scan is null, or empty for the supplies.
 *
 * @param beneficiaryDocumentType   the beneficiary's document type read
 * @param beneficiaryDocumentNumber the beneficiary's document number read
 * @param usedSupplies              the inputs read
 * @param evaluationDate            the evaluation date read
 * @param securementDate            the securement date read
 */
public record ReadingResponse(
    String beneficiaryDocumentType,
    String beneficiaryDocumentNumber,
    List<SupplyResponse> usedSupplies,
    LocalDateTime evaluationDate,
    LocalDateTime securementDate
) {
}
