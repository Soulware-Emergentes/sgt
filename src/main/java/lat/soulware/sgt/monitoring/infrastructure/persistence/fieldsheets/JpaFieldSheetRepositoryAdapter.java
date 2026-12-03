package lat.soulware.sgt.monitoring.infrastructure.persistence.fieldsheets;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;

import lat.soulware.sgt.monitoring.domain.model.aggregates.FieldSheet;
import lat.soulware.sgt.monitoring.domain.model.exceptions.FieldSheetNotFoundException;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.EvaluationDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetCode;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetReading;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetScan;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.FieldSheetStatus;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.MeasurementUnit;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.Quantity;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReadingProgress;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReviewDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanKey;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SecurementDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SubmissionDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SubmissionYear;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.Supply;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.SupplyName;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.TaskCode;
import lat.soulware.sgt.monitoring.domain.repositories.FieldSheetRepository;
import lat.soulware.sgt.monitoring.infrastructure.persistence.fieldsheets.jpa.FieldSheetEntity;
import lat.soulware.sgt.monitoring.infrastructure.persistence.fieldsheets.jpa.FieldSheetJpaRepository;
import lat.soulware.sgt.monitoring.infrastructure.persistence.fieldsheets.jpa.ReadingColumns;
import lat.soulware.sgt.monitoring.infrastructure.persistence.fieldsheets.jpa.SupplyRow;
import lat.soulware.sgt.monitoring.publishedlanguage.FieldSheetId;
import lat.soulware.sgt.people.publishedlanguage.BeneficiaryLegalDocument;
import lat.soulware.sgt.people.publishedlanguage.FieldAgentId;
import lat.soulware.sgt.people.publishedlanguage.GeneralManagementAssistantId;
import lat.soulware.sgt.people.publishedlanguage.LegalDocumentType;
import lat.soulware.sgt.shared.domain.model.exceptions.EntityNotFoundException;
import lat.soulware.sgt.shared.infrastructure.persistence.adapter.JpaRepositoryToDomainRepositoryAdapter;

/** Stores field sheets in {@code field_sheets}, their supplies in {@code field_sheet_supplies}. */
@Repository
public class JpaFieldSheetRepositoryAdapter
    extends JpaRepositoryToDomainRepositoryAdapter<FieldSheet, FieldSheetId, FieldSheetEntity, UUID>
    implements FieldSheetRepository {

    /** How {@code reading_status} names each stage of a reading. */
    private static final String NOT_REQUESTED = "NOT_REQUESTED";
    private static final String STARTED = "STARTED";
    private static final String DONE = "DONE";
    private static final String FAILED = "FAILED";

    private final FieldSheetJpaRepository delegate;
    private final ApplicationEventPublisher publisher;

    public JpaFieldSheetRepositoryAdapter(FieldSheetJpaRepository delegate, ApplicationEventPublisher publisher) {
        this.delegate = delegate;
        this.publisher = publisher;
    }

    @Override
    protected FieldSheetJpaRepository delegate() {
        return this.delegate;
    }

    @Override
    protected ApplicationEventPublisher publisher() {
        return this.publisher;
    }

    @Override
    protected FieldSheetEntity toEntity(FieldSheet aggregate) {
        boolean isReviewed = aggregate.getReviewedBy() != null;
        UUID reviewedBy = isReviewed
            ? aggregate.getReviewedBy().value()
            : null;
        boolean hasReviewDate = aggregate.getReviewDate() != null;
        LocalDateTime reviewDate = hasReviewDate
            ? aggregate.getReviewDate().value()
            : null;
        boolean isEvaluated = aggregate.getEvaluationDate() != null;
        LocalDateTime evaluationDate = isEvaluated
            ? aggregate.getEvaluationDate().value()
            : null;
        boolean statesSecurement = aggregate.getSecurementDate() != null;
        LocalDateTime securementDate = statesSecurement
            ? aggregate.getSecurementDate().value()
            : null;
        BeneficiaryLegalDocument beneficiary = aggregate.getBeneficiaryLegalDocument();
        boolean namesABeneficiary = Objects.nonNull(beneficiary);
        String beneficiaryDocumentType = namesABeneficiary
            ? beneficiary.type().name()
            : null;
        String beneficiaryDocumentNumber = namesABeneficiary
            ? beneficiary.number()
            : null;
        boolean isFingerprinted = aggregate.getScanFingerprint() != null;
        String scanFingerprint = isFingerprinted
            ? aggregate.getScanFingerprint().value()
            : null;
        List<SupplyRow> supplies = toRows(aggregate.getUsedSupplies());

        return new FieldSheetEntity(
            aggregate.getId().value(),
            aggregate.getCode().value(),
            aggregate.getTaskCode().value(),
            beneficiaryDocumentType,
            beneficiaryDocumentNumber,
            evaluationDate,
            securementDate,
            toColumns(aggregate.getReadingProgress()),
            aggregate.getScan().key().value(),
            aggregate.getScan().sizeInBytes(),
            scanFingerprint,
            aggregate.getSubmittedBy().value(),
            aggregate.getSubmissionDate().value(),
            aggregate.getStatus().name(),
            reviewedBy,
            reviewDate,
            supplies
        );
    }

    @Override
    protected FieldSheet toAggregate(FieldSheetEntity entity) {
        boolean isReviewed = entity.getReviewedBy() != null;
        GeneralManagementAssistantId reviewedBy = isReviewed
            ? new GeneralManagementAssistantId(entity.getReviewedBy())
            : null;
        boolean hasReviewDate = entity.getReviewDate() != null;
        ReviewDate reviewDate = hasReviewDate
            ? new ReviewDate(entity.getReviewDate())
            : null;
        boolean isEvaluated = entity.getEvaluationDate() != null;
        EvaluationDate evaluationDate = isEvaluated
            ? new EvaluationDate(entity.getEvaluationDate())
            : null;
        boolean statesSecurement = entity.getSecurementDate() != null;
        SecurementDate securementDate = statesSecurement
            ? new SecurementDate(entity.getSecurementDate())
            : null;
        boolean namesABeneficiary = entity.getBeneficiaryDocumentType() != null;
        BeneficiaryLegalDocument beneficiary = namesABeneficiary
            ? new BeneficiaryLegalDocument(
                LegalDocumentType.valueOf(entity.getBeneficiaryDocumentType()),
                entity.getBeneficiaryDocumentNumber()
            )
            : null;
        boolean isFingerprinted = entity.getScanFingerprint() != null;
        ScanFingerprint scanFingerprint = isFingerprinted
            ? new ScanFingerprint(entity.getScanFingerprint())
            : null;
        List<Supply> supplies = toSupplies(entity.getSupplies());

        return FieldSheet.reconstitute(
            new FieldSheetId(entity.getId()),
            FieldSheetCode.parse(entity.getCode()),
            new TaskCode(entity.getTaskCode()),
            FieldSheetStatus.valueOf(entity.getStatus()),
            beneficiary,
            supplies,
            evaluationDate,
            securementDate,
            toProgress(entity.getReading()),
            new FieldSheetScan(new ScanKey(entity.getScanKey()), entity.getScanSize()),
            scanFingerprint,
            new FieldAgentId(entity.getSubmittedBy()),
            new SubmissionDate(entity.getSubmissionDate()),
            reviewedBy,
            reviewDate
        );
    }

    private static ReadingColumns toColumns(ReadingProgress progress) {
        return switch (progress) {
            case ReadingProgress.NotRequested notRequested -> nothingRead(NOT_REQUESTED, null);
            case ReadingProgress.Started(int attempts) -> nothingRead(STARTED, attempts);
            case ReadingProgress.Failed failed -> nothingRead(FAILED, null);
            case ReadingProgress.Done(FieldSheetReading reading) -> doneReading(reading);
        };
    }

    private static ReadingColumns nothingRead(String status, Integer attempts) {
        return new ReadingColumns(status, attempts, null, null, null, null, List.of());
    }

    private static ReadingColumns doneReading(FieldSheetReading reading) {
        BeneficiaryLegalDocument beneficiary = reading.beneficiaryLegalDocument();
        boolean namesABeneficiary = beneficiary != null;
        boolean statesEvaluation = reading.evaluationDate() != null;
        boolean statesSecurement = reading.securementDate() != null;

        return new ReadingColumns(
            DONE,
            null,
            namesABeneficiary ? beneficiary.type().name() : null,
            namesABeneficiary ? beneficiary.number() : null,
            statesEvaluation ? reading.evaluationDate().value() : null,
            statesSecurement ? reading.securementDate().value() : null,
            toRows(reading.usedSupplies())
        );
    }

    private static ReadingProgress toProgress(ReadingColumns columns) {
        return switch (columns.status()) {
            case STARTED -> new ReadingProgress.Started(columns.attempts());
            case DONE -> new ReadingProgress.Done(toReading(columns));
            case FAILED -> new ReadingProgress.Failed();
            case NOT_REQUESTED -> new ReadingProgress.NotRequested();
            default -> throw new IllegalStateException("Unknown reading status %s".formatted(columns.status()));
        };
    }

    private static FieldSheetReading toReading(ReadingColumns columns) {
        boolean namesABeneficiary = columns.beneficiaryDocumentType() != null;
        boolean statesEvaluation = columns.evaluationDate() != null;
        boolean statesSecurement = columns.securementDate() != null;

        return new FieldSheetReading(
            namesABeneficiary
                ? new BeneficiaryLegalDocument(
                    LegalDocumentType.valueOf(columns.beneficiaryDocumentType()),
                    columns.beneficiaryDocumentNumber()
                )
                : null,
            toSupplies(columns.supplies()),
            statesEvaluation ? new EvaluationDate(columns.evaluationDate()) : null,
            statesSecurement ? new SecurementDate(columns.securementDate()) : null
        );
    }

    private static List<SupplyRow> toRows(List<Supply> supplies) {
        return supplies.stream()
            .map(supply -> new SupplyRow(
                supply.name().value(),
                supply.quantity().value(),
                supply.quantity().unit().name()
            ))
            .toList();
    }

    private static List<Supply> toSupplies(List<SupplyRow> rows) {
        return rows.stream()
            .map(row -> new Supply(
                new SupplyName(row.getName()),
                new Quantity(row.getAmount(), MeasurementUnit.valueOf(row.getUnit()))
            ))
            .toList();
    }

    @Override
    public Optional<FieldSheet> findLastSubmittedIn(SubmissionYear year) {
        String yearSuffix = "-%d".formatted(year.value());

        return this.delegate.findFirstByCodeEndingWithOrderByCodeDesc(yearSuffix)
            .map(this::toAggregate);
    }

    @Override
    protected UUID keyOf(FieldSheetEntity entity) {
        return entity.getId();
    }

    @Override
    protected EntityNotFoundException notFound(Collection<FieldSheetId> missing) {
        return new FieldSheetNotFoundException(missing);
    }
}
