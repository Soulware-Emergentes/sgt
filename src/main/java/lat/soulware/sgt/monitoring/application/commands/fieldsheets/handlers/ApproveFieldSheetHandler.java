package lat.soulware.sgt.monitoring.application.commands.fieldsheets.handlers;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lat.soulware.sgt.monitoring.application.commands.fieldsheets.intent.ApproveFieldSheet;
import lat.soulware.sgt.monitoring.domain.model.aggregates.FieldSheet;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ReviewDate;
import lat.soulware.sgt.monitoring.domain.model.valueobjects.ScanFingerprint;
import lat.soulware.sgt.monitoring.domain.repositories.FieldSheetRepository;
import lat.soulware.sgt.monitoring.domain.services.ScanStore;
import lat.soulware.sgt.shared.application.commands.handlers.CommandHandler;

/**
 * Records the field sheet's review as an approval, reviewed now, with the data the reviewer confirmed,
 * once its scan is found unchanged since it was submitted.
 */
@Service
@Transactional
public class ApproveFieldSheetHandler implements CommandHandler {

    private final FieldSheetRepository fieldSheetRepository;
    private final ScanStore scanStore;

    public ApproveFieldSheetHandler(FieldSheetRepository fieldSheetRepository, ScanStore scanStore) {
        this.fieldSheetRepository = fieldSheetRepository;
        this.scanStore = scanStore;
    }

    public void handle(ApproveFieldSheet command) {
        FieldSheet fieldSheet = this.fieldSheetRepository.getById(command.fieldSheetId());
        ScanFingerprint currentFingerprint = this.scanStore.fingerprint(fieldSheet.getScan().key());
        fieldSheet.approve(
            command.reviewer(),
            new ReviewDate(LocalDateTime.now()),
            command.beneficiary(),
            command.usedSupplies(),
            command.evaluationDate(),
            command.securementDate(),
            currentFingerprint
        );
        this.fieldSheetRepository.save(fieldSheet);
    }
}
