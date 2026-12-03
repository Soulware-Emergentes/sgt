package lat.soulware.sgt.monitoring.application.queries.fieldsheets.criteria;

import java.util.UUID;

import lat.soulware.sgt.shared.application.queries.criteria.QueryCriteria;

/**
 * One field sheet.
 *
 * @param id          the field sheet's identity
 * @param submittedBy the field agent it must have been submitted by, null for anyone
 */
public record FieldSheetById(UUID id, UUID submittedBy) implements QueryCriteria {
}
