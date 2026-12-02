package lat.soulware.sgt.monitoring.infrastructure.persistence.fieldsheets.jpa;

import java.time.LocalDateTime;
import java.util.List;

/**
 * The columns of {@code field_sheets} holding the automatic reading of its scan, with the supplies
 * read as rows of {@code field_sheet_read_supplies}.
 *
 * @param status                    the reading's status, by name
 * @param attempts                  the tries made so far, null unless the reading is under way
 * @param beneficiaryDocumentType   the document type read, null when none was
 * @param beneficiaryDocumentNumber the document number read, null when none was
 * @param evaluationDate            the evaluation date read, null when none was
 * @param securementDate            the securement date read, null when none was
 * @param supplies                  the supplies read, in order
 */
public record ReadingColumns(
    String status,
    Integer attempts,
    String beneficiaryDocumentType,
    String beneficiaryDocumentNumber,
    LocalDateTime evaluationDate,
    LocalDateTime securementDate,
    List<SupplyRow> supplies
) {

    public ReadingColumns {
        supplies = List.copyOf(supplies);
    }
}
