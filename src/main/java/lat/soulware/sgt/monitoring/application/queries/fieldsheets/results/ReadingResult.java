package lat.soulware.sgt.monitoring.application.queries.fieldsheets.results;

import java.time.LocalDateTime;
import java.util.List;

import lat.soulware.sgt.shared.application.queries.results.QueryResult;

/**
 * What a field sheet's scan was read to say, as the suggestion its reviewer starts from. Whatever
 * could not be made out of the scan is null, or empty for the supplies.
 *
 * @param beneficiaryDocumentType   the beneficiary's document type read, by name
 * @param beneficiaryDocumentNumber the beneficiary's document number read
 * @param usedSupplies              the inputs read
 * @param evaluationDate            the evaluation date read
 * @param securementDate            the securement date read
 */
public record ReadingResult(
    String beneficiaryDocumentType,
    String beneficiaryDocumentNumber,
    List<SupplyResult> usedSupplies,
    LocalDateTime evaluationDate,
    LocalDateTime securementDate
) implements QueryResult {

    public ReadingResult {
        usedSupplies = List.copyOf(usedSupplies);
    }
}
