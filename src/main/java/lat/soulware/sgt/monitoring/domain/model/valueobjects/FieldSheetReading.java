package lat.soulware.sgt.monitoring.domain.model.valueobjects;

import java.util.List;

import lat.soulware.sgt.people.publishedlanguage.BeneficiaryLegalDocument;
import lat.soulware.sgt.shared.domain.model.valueobjects.ValueObject;

/**
 * What a field sheet's scanned PDF was read to say, before a reviewer confirms it. It is a
 * suggestion: the reviewer compares it against the scan and approves with what the scan actually
 * says. Whatever could not be made out of the scan is left null, or empty for the supplies.
 *
 * @param beneficiaryLegalDocument the evaluated beneficiary's legal document, null when unreadable
 * @param usedSupplies             the inputs the beneficiary used, empty when none could be read
 * @param evaluationDate           when the evaluation took place, null when unreadable
 * @param securementDate           the securement date, null when unreadable or not stated
 */
public record FieldSheetReading(
    BeneficiaryLegalDocument beneficiaryLegalDocument,
    List<Supply> usedSupplies,
    EvaluationDate evaluationDate,
    SecurementDate securementDate
) implements ValueObject {

    public FieldSheetReading {
        usedSupplies = List.copyOf(usedSupplies);
    }

    /** @return a reading of a scan nothing could be made out of */
    public static FieldSheetReading nothingRead() {
        return new FieldSheetReading(null, List.of(), null, null);
    }
}
