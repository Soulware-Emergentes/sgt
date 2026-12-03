package lat.soulware.sgt.monitoring.infrastructure.persistence.fieldsheets.jpa;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import org.hibernate.annotations.DynamicUpdate;

/**
 * The row storing a field sheet, with its supplies in order, and what its scan was read to say.
 *
 * <p>Updates write only the columns that changed. A field sheet's delivery and the reading of its scan
 * run at once after it is submitted, each loading and saving the whole field sheet; writing every
 * column would let whichever saves last put back what the other changed. They change different
 * columns, so each keeps the other's change.
 */
@Entity
@DynamicUpdate
@Table(name = "field_sheets")
public class FieldSheetEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(name = "task_code", nullable = false)
    private String taskCode;

    @Column(name = "beneficiary_document_type")
    private String beneficiaryDocumentType;

    @Column(name = "beneficiary_document_number")
    private String beneficiaryDocumentNumber;

    @Column(name = "evaluation_date")
    private LocalDateTime evaluationDate;

    @Column(name = "securement_date")
    private LocalDateTime securementDate;

    @Column(name = "reading_status", nullable = false)
    private String readingStatus;

    @Column(name = "reading_attempts", nullable = false)
    private Integer readingAttempts;

    @Column(name = "read_beneficiary_document_type")
    private String readBeneficiaryDocumentType;

    @Column(name = "read_beneficiary_document_number")
    private String readBeneficiaryDocumentNumber;

    @Column(name = "read_evaluation_date")
    private LocalDateTime readEvaluationDate;

    @Column(name = "read_securement_date")
    private LocalDateTime readSecurementDate;

    @Column(name = "scan_key", nullable = false)
    private String scanKey;

    @Column(name = "scan_size", nullable = false)
    private long scanSize;

    @Column(name = "scan_fingerprint")
    private String scanFingerprint;

    @Column(name = "submitted_by", nullable = false)
    private UUID submittedBy;

    @Column(name = "submission_date", nullable = false)
    private LocalDateTime submissionDate;

    @Column(nullable = false)
    private String status;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "review_date")
    private LocalDateTime reviewDate;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "field_sheet_supplies", joinColumns = @JoinColumn(name = "field_sheet_id"))
    @OrderColumn(name = "position")
    private List<SupplyRow> supplies = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "field_sheet_read_supplies", joinColumns = @JoinColumn(name = "field_sheet_id"))
    @OrderColumn(name = "position")
    private List<SupplyRow> readSupplies = new ArrayList<>();

    /** For JPA. */
    protected FieldSheetEntity() {
    }

    public FieldSheetEntity(
        UUID id,
        String code,
        String taskCode,
        String beneficiaryDocumentType,
        String beneficiaryDocumentNumber,
        LocalDateTime evaluationDate,
        LocalDateTime securementDate,
        ReadingColumns reading,
        String scanKey,
        long scanSize,
        String scanFingerprint,
        UUID submittedBy,
        LocalDateTime submissionDate,
        String status,
        UUID reviewedBy,
        LocalDateTime reviewDate,
        List<SupplyRow> supplies
    ) {
        this.id = id;
        this.code = code;
        this.taskCode = taskCode;
        this.beneficiaryDocumentType = beneficiaryDocumentType;
        this.beneficiaryDocumentNumber = beneficiaryDocumentNumber;
        this.evaluationDate = evaluationDate;
        this.securementDate = securementDate;
        this.readingStatus = reading.status();
        this.readingAttempts = reading.attempts();
        this.readBeneficiaryDocumentType = reading.beneficiaryDocumentType();
        this.readBeneficiaryDocumentNumber = reading.beneficiaryDocumentNumber();
        this.readEvaluationDate = reading.evaluationDate();
        this.readSecurementDate = reading.securementDate();
        this.readSupplies = new ArrayList<>(reading.supplies());
        this.scanKey = scanKey;
        this.scanSize = scanSize;
        this.scanFingerprint = scanFingerprint;
        this.submittedBy = submittedBy;
        this.submissionDate = submissionDate;
        this.status = status;
        this.reviewedBy = reviewedBy;
        this.reviewDate = reviewDate;
        this.supplies = new ArrayList<>(supplies);
    }

    public UUID getId() {
        return this.id;
    }

    public String getCode() {
        return this.code;
    }

    public String getTaskCode() {
        return this.taskCode;
    }

    public String getBeneficiaryDocumentType() {
        return this.beneficiaryDocumentType;
    }

    public String getBeneficiaryDocumentNumber() {
        return this.beneficiaryDocumentNumber;
    }

    public LocalDateTime getEvaluationDate() {
        return this.evaluationDate;
    }

    public LocalDateTime getSecurementDate() {
        return this.securementDate;
    }

    public ReadingColumns getReading() {
        return new ReadingColumns(
            this.readingStatus,
            this.readingAttempts,
            this.readBeneficiaryDocumentType,
            this.readBeneficiaryDocumentNumber,
            this.readEvaluationDate,
            this.readSecurementDate,
            this.readSupplies
        );
    }

    public String getScanKey() {
        return this.scanKey;
    }

    public long getScanSize() {
        return this.scanSize;
    }

    public String getScanFingerprint() {
        return this.scanFingerprint;
    }

    public UUID getSubmittedBy() {
        return this.submittedBy;
    }

    public LocalDateTime getSubmissionDate() {
        return this.submissionDate;
    }

    public String getStatus() {
        return this.status;
    }

    public UUID getReviewedBy() {
        return this.reviewedBy;
    }

    public LocalDateTime getReviewDate() {
        return this.reviewDate;
    }

    public List<SupplyRow> getSupplies() {
        return this.supplies;
    }
}
