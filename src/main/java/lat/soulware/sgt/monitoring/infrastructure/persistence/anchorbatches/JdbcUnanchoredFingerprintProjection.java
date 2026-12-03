package lat.soulware.sgt.monitoring.infrastructure.persistence.anchorbatches;

import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import lat.soulware.sgt.monitoring.application.queries.anchorbatches.criteria.UnanchoredFingerprints;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.projections.UnanchoredFingerprintProjection;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.results.UnanchoredFingerprintResult;
import lat.soulware.sgt.monitoring.application.queries.anchorbatches.results.UnanchoredFingerprintsResult;

/** Reads the fingerprints no batch anchored straight from the field sheets and the batches. */
@Component
public class JdbcUnanchoredFingerprintProjection implements UnanchoredFingerprintProjection {

    /** Field sheets submitted before scans were fingerprinted have nothing to anchor. */
    private static final String FIND_UNANCHORED = """
        SELECT field_sheet.id, field_sheet.scan_fingerprint
        FROM field_sheets field_sheet
        WHERE field_sheet.scan_fingerprint IS NOT NULL
            AND NOT EXISTS (
                SELECT 1
                FROM anchor_batch_fingerprints anchored
                    JOIN anchor_batches batch ON batch.id = anchored.anchor_batch_id
                WHERE anchored.field_sheet_id = field_sheet.id
                    AND batch.status <> 'FAILED'
            )
        ORDER BY field_sheet.submission_date, field_sheet.id
        LIMIT :limit""";

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcUnanchoredFingerprintProjection(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public UnanchoredFingerprintsResult findUnanchored(UnanchoredFingerprints criteria) {
        return new UnanchoredFingerprintsResult(this.jdbc.query(
            FIND_UNANCHORED,
            new MapSqlParameterSource("limit", criteria.limit()),
            (row, rowNumber) -> new UnanchoredFingerprintResult(
                row.getObject("id", UUID.class),
                row.getString("scan_fingerprint")
            )
        ));
    }
}
